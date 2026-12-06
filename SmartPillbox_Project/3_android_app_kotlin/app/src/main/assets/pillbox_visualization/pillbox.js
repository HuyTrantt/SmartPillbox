
(function () {
    "use strict";

    const $ = (id) => document.getElementById(id);

    const box = $("box");
    const lid = $("lid");
    const pillFly = $("pillFly");


    // =========================
    // THÔNG TIN TRẠNG THÁI
    // =========================

    const STATE_INFO = {
        NORMAL: { key: "normal" },

        WAITING_MEDICATION: { key: "waiting" },

        LID_OPEN: { key: "open" },

        MEDICATION_TAKEN: { key: "taken" },

        MISSED_MEDICATION: { key: "missed" },

        WRONG_TIME: { key: "wrong" },

        REFILL_MODE: { key: "refill" }
    };

    // =========================
    // ANIMATION NẮP
    // =========================

    const HINGE_Y = 78;

    let lidK = 1;
    let lidTarget = 1;
    let lidRaf = null;

    const reduceMotion =
        window.matchMedia &&
        window.matchMedia(
            "(prefers-reduced-motion: reduce)"
        ).matches;

    function applyLid() {
        lid.setAttribute(
            "transform",
            "translate(0 " + HINGE_Y + ")" +
            " scale(1 " + lidK.toFixed(3) + ")" +
            " translate(0 -" + HINGE_Y + ")"
        );

        lid.setAttribute(
            "data-inner",
            lidK < 0 ? "1" : "0"
        );
    }

    function stepLid() {
        const diff = lidTarget - lidK;

        if (Math.abs(diff) < 0.01) {
            lidK = lidTarget;

            applyLid();

            lidRaf = null;

            return;
        }

        lidK += diff * 0.16;

        applyLid();

        lidRaf = requestAnimationFrame(stepLid);
    }

    function setLid(open) {
        lidTarget = open ? -1.12 : 1;

        if (reduceMotion) {
            lidK = lidTarget;
            applyLid();
            return;
        }

        if (!lidRaf) {
            lidRaf = requestAnimationFrame(stepLid);
        }
    }

    // =========================
    // ANIMATION THUỐC
    // =========================

    function popPill() {
        pillFly.classList.remove("go");

        // Force browser restart animation
        void pillFly.getBoundingClientRect();

        pillFly.classList.add("go");
    }

    // =========================
    // CẬP NHẬT TRẠNG THÁI
    // =========================

    let previousState = "";

    function normalizeState(state) {
        if (!state) {
            return "NORMAL";
        }

        return String(state)
            .trim()
            .toUpperCase();
    }

    function updatePillbox(data) {
        if (!data) {
            return;
        }

        const stateName = normalizeState(data.state);

        const st = STATE_INFO[stateName] ||
                   STATE_INFO.NORMAL;

        const lidOpen = Boolean(data.lidOpen);
        const touch = Boolean(data.touch);
        const refill = Boolean(data.refill);

        const led = Boolean(data.led);
        const buzzer = Boolean(data.buzzer);

        const wrongTime = stateName === "WRONG_TIME";

        // =========================
        // TRẠNG THÁI SVG
        // =========================

        box.setAttribute("data-key", st.key);

        box.setAttribute(
            "data-touch",
            touch ? "1" : "0"
        );

        box.setAttribute(
            "data-refill",
            refill ? "1" : "0"
        );

        // LED
        let ledMode = "off";

        if (led) {
            ledMode = wrongTime
                ? "blink"
                : "solid";
        }

        box.setAttribute("data-led", ledMode);

        // Còi
        let buzzerMode = "off";

        if (buzzer) {
            buzzerMode = wrongTime
                ? "fast"
                : "slow";
        }

        box.setAttribute(
            "data-buzz",
            buzzerMode
        );

        // =========================
        // NẮP HỘP
        // =========================

        setLid(lidOpen);
        // =========================
        // ANIMATION LẤY THUỐC
        // =========================

        if (
            stateName === "MEDICATION_TAKEN" &&
            previousState !== "MEDICATION_TAKEN"
        ) {
            popPill();
        }

        previousState = stateName;

        // =========================
        // THEME
        // =========================

        if (data.theme) {
            setTheme(data.theme);
        }
    }

    // =========================
    // THEME
    // =========================

    function setTheme(theme) {
        const normalized = String(theme)
            .toLowerCase();

        document.documentElement.setAttribute(
            "data-theme",
            normalized === "dark"
                ? "dark"
                : "light"
        );
    }

    // =========================
    // API DÀNH CHO ANDROID
    // =========================

    window.updatePillbox = updatePillbox;

    window.setPillboxTheme = setTheme;

    // =========================
    // TRẠNG THÁI MẶC ĐỊNH
    // =========================

    updatePillbox({
        state: "NORMAL",
        lidOpen: false,
        touch: false,
        refill: false,
        led: false,
        buzzer: false,
        theme: "light"
    });

})();
