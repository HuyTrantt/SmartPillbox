import { onValueCreated } from "firebase-functions/v2/database";
import { onSchedule } from "firebase-functions/v2/scheduler";
import * as logger from "firebase-functions/logger";
import { initializeApp } from "firebase-admin/app";
import { getDatabase, ServerValue } from "firebase-admin/database";
import { getMessaging } from "firebase-admin/messaging";

initializeApp();

// Phải trùng region của Realtime Database (asia-southeast1), nếu không trigger sẽ không chạy.
const REGION = "asia-southeast1";
const ANDROID_CHANNEL_ID = "pillbox_alerts"; // khớp NotificationHelper.CHANNEL_ID bên Android

const OFFLINE_AFTER_MS = 5 * 60 * 1000;
const LOW_BATTERY_PERCENT = 20;
const LOW_BATTERY_RESET_PERCENT = 25;

type PillboxEvent = {
  type?: string;
  message?: string;
  createdAt?: number;
  notificationSent?: boolean;
};

type DeviceNode = {
  telemetry?: { lastSeenAt?: number; batteryPercent?: number | null };
  alertState?: { offlineNotified?: boolean; lowBatteryNotified?: boolean };
};

const TITLES: Record<string, string> = {
  MEDICINE_REMINDER: "Đến giờ uống thuốc",
  WRONG_TIME: "Mở hộp sai giờ",
  MISSED_MEDICATION: "Chưa lấy thuốc",
  MEDICATION_TAKEN: "Đã lấy thuốc",
  LOW_BATTERY: "Pin hộp thuốc yếu",
  DEVICE_OFFLINE: "Hộp thuốc mất kết nối"
};

const INVALID_TOKEN_CODES = new Set([
  "messaging/registration-token-not-registered",
  "messaging/invalid-registration-token"
]);

/**
 * Gửi FCM khi có event mới.
 * - Chống gửi trùng: "chiếm" cờ notificationSent bằng transaction trước khi gửi,
 *   nên trigger bị giao lại (at-least-once) cũng không gửi lần hai.
 * - Dọn token FCM không còn hợp lệ.
 */
export const onPillboxEventCreated = onValueCreated(
  { ref: "/devices/{deviceId}/events/{eventId}", region: REGION },
  async (event) => {
    const { deviceId, eventId } = event.params;
    const payload = event.data.val() as PillboxEvent | null;
    if (!payload || payload.notificationSent === true) return;

    const type = payload.type;
    if (!type || !(type in TITLES)) {
      logger.warn("Bỏ qua event có type không hợp lệ", { deviceId, eventId, type });
      return;
    }

    const db = getDatabase();
    const tokensSnap = await db.ref(`/devices/${deviceId}/fcmTokens`).get();
    const tokensObject = (tokensSnap.val() ?? {}) as Record<string, boolean>;
    const tokens = Object.keys(tokensObject).filter((token) => tokensObject[token] === true);
    if (tokens.length === 0) {
      logger.info("Chưa có FCM token, không gửi push", { deviceId, eventId });
      return;
    }

    const sentRef = db.ref(`/devices/${deviceId}/events/${eventId}/notificationSent`);
    const claim = await sentRef.transaction((current) => (current === true ? undefined : true));
    if (!claim.committed) {
      logger.info("Event đã được xử lý, bỏ qua", { deviceId, eventId });
      return;
    }

    const result = await getMessaging().sendEachForMulticast({
      tokens,
      notification: {
        title: TITLES[type],
        body: payload.message ?? TITLES[type]
      },
      data: { deviceId, eventId, eventType: type },
      android: {
        priority: "high",
        notification: { channelId: ANDROID_CHANNEL_ID }
      }
    });

    const invalid: Record<string, null> = {};
    result.responses.forEach((response, index) => {
      const code = response.error?.code;
      if (code && INVALID_TOKEN_CODES.has(code)) {
        invalid[`fcmTokens/${tokens[index]}`] = null;
      }
    });
    if (Object.keys(invalid).length > 0) {
      await db.ref(`/devices/${deviceId}`).update(invalid);
    }

    if (result.successCount === 0) {
      // Không gửi được cho token nào: trả cờ về false để dễ truy vết.
      await sentRef.set(false);
      logger.error("Gửi FCM thất bại cho mọi token", { deviceId, eventId });
    }
  }
);

async function pushEvent(deviceId: string, type: string, message: string): Promise<void> {
  await getDatabase().ref(`/devices/${deviceId}/events`).push({
    type,
    message,
    createdAt: ServerValue.TIMESTAMP,
    notificationSent: false
  });
}

/**
 * Mỗi 5 phút kiểm tra từng thiết bị:
 * - DEVICE_OFFLINE khi lastSeenAt quá cũ (chỉ báo một lần cho tới khi thiết bị online lại).
 * - LOW_BATTERY khi pin dưới ngưỡng (có độ trễ để không báo lặp quanh ngưỡng).
 * Lưu ý: đọc cả /devices nên phù hợp quy mô nhỏ. Khi có nhiều thiết bị, tách chỉ mục riêng.
 */
export const checkDeviceHealth = onSchedule(
  { schedule: "every 5 minutes", region: REGION, timeZone: "Asia/Ho_Chi_Minh" },
  async () => {
    const db = getDatabase();
    const snap = await db.ref("/devices").get();
    const devices = (snap.val() ?? {}) as Record<string, DeviceNode>;
    const now = Date.now();

    for (const [deviceId, device] of Object.entries(devices)) {
      const alert = device.alertState ?? {};
      const updates: Record<string, boolean> = {};

      const lastSeenAt = device.telemetry?.lastSeenAt;
      if (typeof lastSeenAt === "number" && lastSeenAt > 0) {
        const offline = now - lastSeenAt > OFFLINE_AFTER_MS;
        if (offline && alert.offlineNotified !== true) {
          await pushEvent(deviceId, "DEVICE_OFFLINE", "Hộp thuốc đã mất kết nối quá 5 phút");
          updates["alertState/offlineNotified"] = true;
        } else if (!offline && alert.offlineNotified === true) {
          updates["alertState/offlineNotified"] = false;
        }
      }

      const battery = device.telemetry?.batteryPercent;
      if (typeof battery === "number") {
        if (battery < LOW_BATTERY_PERCENT && alert.lowBatteryNotified !== true) {
          await pushEvent(deviceId, "LOW_BATTERY", `Pin còn ${Math.round(battery)}%`);
          updates["alertState/lowBatteryNotified"] = true;
        } else if (battery >= LOW_BATTERY_RESET_PERCENT && alert.lowBatteryNotified === true) {
          updates["alertState/lowBatteryNotified"] = false;
        }
      }

      if (Object.keys(updates).length > 0) {
        await db.ref(`/devices/${deviceId}`).update(updates);
      }
    }
  }
);
