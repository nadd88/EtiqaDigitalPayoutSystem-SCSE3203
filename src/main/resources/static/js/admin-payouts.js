(() => {
    const storageKey = "etiqa-emoney-payouts";
    const samplePayouts = [
        { id: "PAY1001", customerId: "CUS1001", type: "Insurance Benefit", amount: 1500, date: "2026-12-04", time: "10:25", paymentMethod: "Bank Transfer", paymentReference: "BT-20261204-1001", remarks: "Approved insurance benefit payout.", status: "completed", voidReason: "", voidedAt: "", history: [
            { status: "pending", at: "2026-12-04T10:25:00", remark: "Payout record created." },
            { status: "processing", at: "2026-12-04T11:10:00", remark: "Bank transfer initiated." },
            { status: "completed", at: "2026-12-04T12:05:00", remark: "Payout completed successfully." }
        ] },
        { id: "PAY1002", customerId: "CUS1002", type: "Maturity Benefit", amount: 2300, date: "2026-12-03", time: "14:10", paymentMethod: "Bank Transfer", paymentReference: "BT-20261203-1002", remarks: "Policy maturity benefit.", status: "processing", voidReason: "", voidedAt: "", history: [
            { status: "pending", at: "2026-12-03T14:10:00", remark: "Payout record created." },
            { status: "processing", at: "2026-12-03T15:20:00", remark: "Payout is being processed." }
        ] },
        { id: "PAY1003", customerId: "CUS1001", type: "Cash Benefit", amount: 450, date: "2026-12-02", time: "09:45", paymentMethod: "Cheque", paymentReference: "CHQ-2026-1003", remarks: "Cash benefit cheque payout.", status: "pending", voidReason: "", voidedAt: "", history: [
            { status: "pending", at: "2026-12-02T09:45:00", remark: "Payout awaiting review." }
        ] },
        { id: "PAY1004", customerId: "CUS1003", type: "Insurance Benefit", amount: 800, date: "2026-12-01", time: "12:05", paymentMethod: "Bank Transfer", paymentReference: "BT-20261201-1004", remarks: "Documentation did not meet payout requirements.", status: "rejected", voidReason: "", voidedAt: "", history: [
            { status: "pending", at: "2026-12-01T12:05:00", remark: "Payout record created." },
            { status: "rejected", at: "2026-12-01T13:15:00", remark: "Rejected: required documents were incomplete." }
        ] },
        { id: "PAY1005", customerId: "CUS1004", type: "Maturity Benefit", amount: 3200, date: "2026-11-28", time: "11:35", paymentMethod: "Other", paymentReference: "PY-20261128-1005", remarks: "Maturity benefit paid by approved alternative method.", status: "completed", voidReason: "", voidedAt: "", history: [
            { status: "pending", at: "2026-11-28T11:35:00", remark: "Payout record created." },
            { status: "processing", at: "2026-11-28T12:20:00", remark: "Alternative payment method selected." },
            { status: "completed", at: "2026-11-28T15:00:00", remark: "Payout completed." }
        ] }
    ];

    function loadPayouts() {
        const saved = localStorage.getItem(storageKey);
        if (saved === null) {
            const initial = samplePayouts.map(payout => ({ ...payout, history: payout.history.map(entry => ({ ...entry })) }));
            localStorage.setItem(storageKey, JSON.stringify(initial));
            return initial;
        }
        try {
            const records = JSON.parse(saved);
            return Array.isArray(records) ? records : samplePayouts.map(payout => ({ ...payout }));
        } catch {
            return samplePayouts.map(payout => ({ ...payout }));
        }
    }

    const payouts = loadPayouts();
    const savePayouts = () => localStorage.setItem(storageKey, JSON.stringify(payouts));
    const titleCase = value => value ? value.charAt(0).toUpperCase() + value.slice(1) : "";

    function formatDate(value) {
        return new Date(`${value}T00:00:00`).toLocaleDateString("en-GB", { day: "2-digit", month: "short", year: "numeric" });
    }
    function formatTime(value) {
        return new Date(`1970-01-01T${value}:00`).toLocaleTimeString("en-GB", { hour: "numeric", minute: "2-digit" });
    }
    function formatTimestamp(value) {
        return value ? new Date(value).toLocaleString("en-GB", { day: "2-digit", month: "short", year: "numeric", hour: "numeric", minute: "2-digit" }) : "—";
    }
    function formatAmount(amount) {
        return `RM ${Number(amount).toLocaleString("en-MY", { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
    }
    function addCell(row, value, className) {
        const cell = document.createElement("td");
        cell.textContent = value;
        if (className) cell.className = className;
        row.append(cell);
    }
    function addStatus(row, status) {
        const cell = document.createElement("td");
        const badge = document.createElement("span");
        badge.className = `status ${status}`;
        badge.textContent = titleCase(status);
        cell.append(badge);
        row.append(cell);
    }
    function findPayout(id) {
        return payouts.find(payout => payout.id === id);
    }

    function updateSummary() {
        document.querySelectorAll("[data-payout-summary]").forEach(element => {
            const key = element.dataset.payoutSummary;
            if (key === "total") element.textContent = String(payouts.length);
            if (key === "amount") element.textContent = formatAmount(payouts.reduce((sum, payout) => sum + Number(payout.amount), 0));
            if (key === "completed") element.textContent = String(payouts.filter(payout => payout.status === "completed").length);
            if (key === "pending") element.textContent = String(payouts.filter(payout => payout.status === "pending").length);
        });
    }

    function openPayoutDetails(payout) {
        document.getElementById("payoutDetailsTitle").textContent = payout.id;
        document.getElementById("payoutDetailCustomer").textContent = payout.customerId;
        document.getElementById("payoutDetailType").textContent = payout.type;
        document.getElementById("payoutDetailAmount").textContent = formatAmount(payout.amount);
        document.getElementById("payoutDetailDate").textContent = `${formatDate(payout.date)} · ${formatTime(payout.time)}`;
        document.getElementById("payoutDetailMethod").textContent = payout.paymentMethod;
        document.getElementById("payoutDetailReference").textContent = payout.paymentReference || "—";
        const status = document.getElementById("payoutDetailStatus");
        status.className = `status ${payout.status}`;
        status.textContent = titleCase(payout.status);
        document.getElementById("payoutDetailRemarks").textContent = payout.remarks || "—";
        const voidRow = document.getElementById("payoutVoidReasonRow");
        voidRow.hidden = payout.status !== "voided";
        document.getElementById("payoutDetailVoidReason").textContent = payout.status === "voided"
            ? `${payout.voidReason || "No reason recorded"} · ${formatTimestamp(payout.voidedAt)}`
            : "";

        const history = document.getElementById("payoutStatusHistory");
        history.replaceChildren();
        payout.history.forEach(entry => {
            const item = document.createElement("li");
            const name = document.createElement("strong");
            const timestamp = document.createElement("small");
            const remark = document.createElement("span");
            name.textContent = titleCase(entry.status);
            timestamp.textContent = formatTimestamp(entry.at);
            remark.textContent = entry.remark;
            item.append(name, timestamp, remark);
            history.append(item);
        });
        document.getElementById("payoutDetailsDialog").showModal();
    }

    function displayAdminPayouts() {
        const body = document.getElementById("adminPayoutsBody");
        if (!body) return;
        const search = document.getElementById("payoutSearch").value.trim().toLowerCase();
        const type = document.getElementById("payoutTypeFilter").value;
        const status = document.getElementById("payoutStatusFilter").value;
        const matches = payouts.filter(payout =>
            (payout.id.toLowerCase().includes(search) || payout.customerId.toLowerCase().includes(search)) &&
            (type === "all" || payout.type === type) &&
            (status === "all" || payout.status === status)
        );
        body.replaceChildren();
        matches.forEach(payout => {
            const row = document.createElement("tr");
            addCell(row, payout.id);
            addCell(row, payout.customerId);
            addCell(row, payout.type);
            addCell(row, formatAmount(payout.amount), "amount");
            addCell(row, formatDate(payout.date));
            addCell(row, payout.paymentMethod);
            addStatus(row, payout.status);
            const actionCell = document.createElement("td");
            const actions = document.createElement("div");
            actions.className = "admin-actions";
            [["Details", "details"], ["Update Status", "update"], ["Void", "void"]].forEach(([label, action]) => {
                if (action === "void" && payout.status === "voided") return;
                if (action === "update" && payout.status === "voided") return;
                const button = document.createElement("button");
                button.type = "button";
                button.className = "admin-action-button";
                button.dataset.payoutAction = action;
                button.dataset.payoutId = payout.id;
                button.textContent = label;
                actions.append(button);
            });
            actionCell.append(actions);
            row.append(actionCell);
            body.append(row);
        });
        document.getElementById("payoutAdminEmpty").hidden = matches.length !== 0;
    }

    function initializeAdminPage() {
        const body = document.getElementById("adminPayoutsBody");
        if (!body) return;
        ["payoutSearch", "payoutTypeFilter", "payoutStatusFilter"].forEach(id => {
            const control = document.getElementById(id);
            control.addEventListener(control.tagName === "SELECT" ? "change" : "input", displayAdminPayouts);
        });
        let statusPayoutId = "";
        let voidPayoutId = "";
        const statusDialog = document.getElementById("payoutStatusDialog");
        const statusForm = document.getElementById("payoutStatusForm");
        const nextStatus = document.getElementById("payoutNextStatus");
        const reasonGroup = document.getElementById("payoutStatusReasonGroup");
        const statusReason = document.getElementById("payoutStatusReason");
        const voidDialog = document.getElementById("voidPayoutDialog");
        const voidForm = document.getElementById("voidPayoutForm");
        const voidReason = document.getElementById("voidPayoutReason");

        body.addEventListener("click", event => {
            const button = event.target.closest("[data-payout-action]");
            if (!button) return;
            const payout = findPayout(button.dataset.payoutId);
            if (!payout) return;
            if (button.dataset.payoutAction === "details") openPayoutDetails(payout);
            if (button.dataset.payoutAction === "update") {
                statusPayoutId = payout.id;
                document.getElementById("payoutStatusMessage").textContent = `${payout.id} is currently ${titleCase(payout.status)}.`;
                nextStatus.replaceChildren();
                ["", "pending", "processing", "completed", "rejected"].forEach(status => {
                    if (status === payout.status) return;
                    const option = document.createElement("option");
                    option.value = status;
                    option.textContent = status ? titleCase(status) : "Select a status";
                    nextStatus.append(option);
                });
                statusReason.value = "";
                reasonGroup.hidden = true;
                statusDialog.showModal();
            }
            if (button.dataset.payoutAction === "void") {
                voidPayoutId = payout.id;
                voidReason.value = "";
                document.getElementById("voidPayoutMessage").textContent = `Confirm that ${payout.id} should be marked Voided.`;
                voidDialog.showModal();
            }
        });

        nextStatus.addEventListener("change", () => {
            reasonGroup.hidden = nextStatus.value !== "rejected";
            statusReason.required = nextStatus.value === "rejected";
        });

        statusForm.onsubmit = event => {
            event.preventDefault();
            if (!statusForm.reportValidity()) return;
            const payout = findPayout(statusPayoutId);
            if (!payout) { statusDialog.close(); return; }
            if (nextStatus.value === "rejected" && statusReason.value.trim().length < 5) {
                statusReason.setCustomValidity("Enter a rejection reason with at least five characters.");
                statusReason.reportValidity();
                return;
            }
            statusReason.setCustomValidity("");
            if (!window.confirm(`Change ${payout.id} status to ${titleCase(nextStatus.value)}?`)) return;
            const timestamp = new Date().toISOString();
            payout.status = nextStatus.value;
            payout.history.push({ status: nextStatus.value, at: timestamp, remark: nextStatus.value === "rejected"
                ? `Rejected: ${statusReason.value.trim()}`
                : `Status changed to ${titleCase(nextStatus.value)} by admin.` });
            savePayouts();
            statusDialog.close();
            displayAdminPayouts();
            updateSummary();
            document.getElementById("payoutManagementNotice").textContent = `${payout.id} status changed to ${titleCase(payout.status)}.`;
            document.getElementById("payoutManagementNotice").hidden = false;
        };

        voidForm.addEventListener("submit", event => {
            event.preventDefault();
            const reason = voidReason.value.trim();
            voidReason.setCustomValidity(reason.length < 5 ? "Enter a void reason with at least five characters." : "");
            if (!voidForm.reportValidity()) return;
            if (!window.confirm(`Permanently void ${voidPayoutId}? The original record will be retained.`)) return;
            const payout = findPayout(voidPayoutId);
            if (!payout) { voidDialog.close(); return; }
            const timestamp = new Date().toISOString();
            payout.status = "voided";
            payout.voidReason = reason;
            payout.voidedAt = timestamp;
            payout.history.push({ status: "voided", at: timestamp, remark: `Voided: ${reason}` });
            savePayouts();
            voidDialog.close();
            displayAdminPayouts();
            updateSummary();
            document.getElementById("payoutManagementNotice").textContent = `${payout.id} was voided. The original payout record was retained.`;
            document.getElementById("payoutManagementNotice").hidden = false;
        });

        const created = new URLSearchParams(window.location.search).get("created");
        if (created) {
            document.getElementById("payoutManagementNotice").textContent = `${created} was recorded successfully.`;
            document.getElementById("payoutManagementNotice").hidden = false;
        }
        displayAdminPayouts();
        updateSummary();
    }

    function generatePayoutId() {
        const highest = payouts.reduce((max, payout) => {
            const number = Number(payout.id.replace(/^PAY/, ""));
            return Number.isFinite(number) ? Math.max(max, number) : max;
        }, 1000);
        return `PAY${highest + 1}`;
    }

    function initializeRecordPage() {
        const form = document.getElementById("recordPayoutForm");
        if (!form) return;
        const customer = document.getElementById("payoutCustomerId");
        const type = document.getElementById("payoutType");
        const amount = document.getElementById("payoutAmount");
        const date = document.getElementById("payoutDate");
        const time = document.getElementById("payoutTime");
        const method = document.getElementById("paymentMethod");
        const reference = document.getElementById("paymentReference");
        const remarks = document.getElementById("payoutRemarks");
        const reviewDialog = document.getElementById("recordPayoutReviewDialog");
        const now = new Date();
        date.value = new Date(now.getTime() - now.getTimezoneOffset() * 60000).toISOString().slice(0, 10);
        time.value = `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`;
        amount.addEventListener("input", () => amount.setCustomValidity(Number(amount.value) <= 0 ? "Enter an amount greater than zero." : ""));

        form.addEventListener("submit", event => {
            event.preventDefault();
            customer.value = customer.value.trim().toUpperCase();
            amount.dispatchEvent(new Event("input"));
            if (!form.reportValidity()) return;
            const payoutId = generatePayoutId();
            document.getElementById("reviewPayoutId").textContent = payoutId;
            document.getElementById("reviewPayoutCustomer").textContent = customer.value;
            document.getElementById("reviewPayoutType").textContent = type.value;
            document.getElementById("reviewPayoutAmount").textContent = formatAmount(Number(amount.value));
            document.getElementById("reviewPayoutDate").textContent = `${formatDate(date.value)} · ${formatTime(time.value)}`;
            document.getElementById("reviewPayoutMethod").textContent = method.value;
            document.getElementById("reviewPayoutReference").textContent = reference.value.trim() || "—";
            document.getElementById("reviewPayoutRemarks").textContent = remarks.value.trim() || "—";
            reviewDialog.dataset.payoutId = payoutId;
            reviewDialog.showModal();
        });

        document.getElementById("confirmRecordPayout").addEventListener("click", () => {
            if (!window.confirm("Confirm recording this payout?")) return;
            const timestamp = new Date().toISOString();
            const payout = {
                id: reviewDialog.dataset.payoutId,
                customerId: customer.value,
                type: type.value,
                amount: Number(amount.value),
                date: date.value,
                time: time.value,
                paymentMethod: method.value,
                paymentReference: reference.value.trim(),
                remarks: remarks.value.trim() || "No additional remarks",
                status: "pending",
                voidReason: "",
                voidedAt: "",
                history: [{ status: "pending", at: timestamp, remark: "Payout recorded by admin in the frontend prototype." }]
            };
            payouts.push(payout);
            savePayouts();
            reviewDialog.close();
            form.reset();
            const notice = document.getElementById("recordPayoutSuccess");
            notice.replaceChildren();
            notice.append(document.createTextNode(`${payout.id} was recorded as Pending. `));
            const link = document.createElement("a");
            link.href = "/payouts/admin?created=" + encodeURIComponent(payout.id);
            link.textContent = "View in Payout Management";
            notice.append(link);
            notice.hidden = false;
        });
    }

    document.querySelectorAll("[data-close-payout-dialog]").forEach(button => {
        button.addEventListener("click", () => button.closest("dialog").close());
    });
    document.querySelectorAll("dialog").forEach(dialog => {
        dialog.addEventListener("click", event => { if (event.target === dialog) dialog.close(); });
    });

    initializeAdminPage();
    initializeRecordPage();
})();
