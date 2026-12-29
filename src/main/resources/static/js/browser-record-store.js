// Browser-only team demo records. The server remains authoritative for wallet funds.
(() => {
    const object = value => value !== null && typeof value === "object" && !Array.isArray(value);
    const text = value => typeof value === "string" && value.trim().length > 0;
    const statuses = ["pending", "processing", "completed", "rejected", "cancelled", "voided"];
    const date = value => typeof value === "string" && /^\d{4}-\d{2}-\d{2}$/.test(value)
        && Number.isFinite(Date.parse(value)) && new Date(value).toISOString().slice(0, 10) === value;
    const common = record => object(record) && text(record.id) && text(record.customerId)
        && text(record.type) && Number.isFinite(record.amount) && record.amount > 0
        && date(record.date) && typeof record.time === "string" && /^([01]\d|2[0-3]):[0-5]\d$/.test(record.time)
        && statuses.includes(record.status) && Array.isArray(record.history) && record.history.length > 0
        && record.history.every(entry => object(entry) && statuses.includes(entry.status)
            && typeof entry.at === "string" && Number.isFinite(Date.parse(entry.at)) && typeof entry.remark === "string");
    const clone = value => structuredClone(value);

    function create({key, label, seed, validate}) {
        let lastGood = [];
        let loadedRaw;
        let blocked = true;
        const valid = records => Array.isArray(records) && records.every(validate)
            && new Set(records.map(record => record.id)).size === records.length;
        if (!valid(seed)) throw new Error("Invalid initial demo records.");
        function notice(message) {
            const id = "record-store-" + key;
            let element = document.getElementById(id);
            if (!message) { if (element) element.remove(); return; }
            if (!element) {
                element = document.createElement("p");
                element.id = id;
                element.className = "browser-storage-notice";
                element.setAttribute("role", "alert");
            }
            element.textContent = label + ": " + message;
            const parent = document.querySelector("dialog[open]") || document.querySelector("main") || document.body;
            parent.prepend(element);
        }
        function load() {
            try {
                const raw = window.localStorage.getItem(key);
                const records = raw === null ? clone(seed) : JSON.parse(raw);
                if (!valid(records)) throw new Error("Invalid saved records.");
                lastGood = clone(records);
                loadedRaw = raw;
                blocked = false;
                if (raw === null) {
                    loadedRaw = JSON.stringify(records);
                    window.localStorage.setItem(key, loadedRaw);
                }
                notice("");
            } catch {
                blocked = true;
                notice("Browser records cannot be read or saved. Existing stored data was kept. Check browser storage settings before continuing.");
            }
            return clone(lastGood);
        }
        function save(records) {
            try {
                if (blocked || !valid(records)) throw new Error("Records unavailable.");
                if (window.localStorage.getItem(key) !== loadedRaw) throw new Error("Another tab changed these records.");
                const raw = JSON.stringify(records);
                window.localStorage.setItem(key, raw);
                loadedRaw = raw;
                lastGood = clone(records);
                notice("");
                return true;
            } catch {
                records.splice(0, records.length, ...clone(lastGood));
                notice("Changes were not saved. Reload to check saved history before retrying. A wallet credit already confirmed by the server remains recorded in wallet and transaction history.");
                return false;
            }
        }
        return Object.freeze({load, save});
    }
    window.EtiqaBrowserRecords = Object.freeze({create,
        isPayout: record => common(record) && text(record.paymentMethod)
            && ["pending", "processing", "completed", "rejected", "cancelled"].includes(record.status),
        isTransaction: record => common(record) && ["payout", "withdrawal", "reinvestment"].includes(record.type)
    });
})();
