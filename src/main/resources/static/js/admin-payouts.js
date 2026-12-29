(() => {
    let payouts = window.EtiqaPayoutDemo.load();
    const savePayouts = () => window.EtiqaPayoutDemo.save(payouts);
    const refreshPayouts = () => { payouts = window.EtiqaPayoutDemo.load(); };
    const allowedStatusChanges = status => ({pending:["processing","rejected"],processing:["completed"]}[status] || []);
    const canEdit = payout => payout.status === "pending";
    const canCancel = canEdit;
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
        voidRow.hidden = !["voided","cancelled"].includes(payout.status);
        document.getElementById("payoutDetailVoidReason").textContent = ["voided","cancelled"].includes(payout.status)
            ? `${payout.cancelReason || payout.voidReason || "No reason recorded"} · ${formatTimestamp(payout.cancelledAt || payout.voidedAt)}`
            : "";

        const history = document.getElementById("payoutStatusHistory");
        history.replaceChildren();
        payout.history.forEach(entry => {
            const item = document.createElement("li");
            const name = document.createElement("strong");
            const timestamp = document.createElement("small");
            const remark = document.createElement("span");
            name.textContent = entry.action === "edited" ? "Details updated" : titleCase(entry.status);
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
            [["View", "details"], ["Edit", "edit"], ["Update Status", "update"], ["Cancel", "cancel"]].forEach(([label, action]) => {
                if (action === "edit" && !canEdit(payout)) return;
                if (action === "cancel" && !canCancel(payout)) return;
                if (action === "update" && !allowedStatusChanges(payout.status).length) return;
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
        const typeFilter = document.getElementById("payoutTypeFilter");
        for (const type of new Set(payouts.map(p => p.type))) {
            if (![...typeFilter.options].some(o => o.value === type)) typeFilter.add(new Option(type, type));
        }
        let editPayoutId = "";
        const editDialog = document.getElementById("editPayoutDialog");
        const editForm = document.getElementById("editPayoutForm");
        const editFields = {customerId:"editPayoutCustomer",type:"editPayoutType",amount:"editPayoutAmount",paymentMethod:"editPayoutMethod",date:"editPayoutDate",time:"editPayoutTime",paymentReference:"editPayoutReference",remarks:"editPayoutRemarks"};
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
            refreshPayouts();
            const payout = findPayout(button.dataset.payoutId);
            if (!payout) return;
            if (button.dataset.payoutAction === "details") openPayoutDetails(payout);
            if (button.dataset.payoutAction === "edit" && canEdit(payout)) {
                editPayoutId = payout.id;
                document.getElementById("editPayoutMessage").textContent = `Editing ${payout.id}. Only pending records can be changed.`;
                for (const [key,id] of Object.entries(editFields)) {
                    const field = document.getElementById(id);
                    if (key === "paymentMethod") field.replaceChildren(new Option("eMoney Wallet", "eMoney Wallet"));
                    if (field.tagName === "SELECT" && ![...field.options].some(o => o.value === payout[key])) field.add(new Option(payout[key],payout[key]));
                    field.value = payout[key] ?? "";
                }
                editDialog.showModal();
            }
            if (button.dataset.payoutAction === "update" && allowedStatusChanges(payout.status).length) {
                statusPayoutId = payout.id;
                document.getElementById("payoutStatusMessage").textContent = `${payout.id} is currently ${titleCase(payout.status)}.`;
                nextStatus.replaceChildren();
                ["", ...allowedStatusChanges(payout.status)].forEach(status => {
                    if (status === payout.status) return;
                    const option = document.createElement("option");
                    option.value = status;
                    option.textContent = status ? titleCase(status) : "Select a status";
                    nextStatus.append(option);
                });
                statusReason.value = "";
                statusReason.setCustomValidity("");
                statusReason.required = false;
                reasonGroup.hidden = true;
                statusDialog.showModal();
            }
            if (button.dataset.payoutAction === "cancel" && canCancel(payout)) {
                voidPayoutId = payout.id;
                voidReason.value = "";
                voidReason.setCustomValidity("");
                document.getElementById("voidPayoutMessage").textContent = `Confirm cancellation of ${payout.id}. No funds will be credited.`;
                voidDialog.showModal();
            }
        });

        function notify(message) {
            displayAdminPayouts(); updateSummary();
            const notice = document.getElementById("payoutManagementNotice");
            notice.textContent = message; notice.hidden = false;
        }
        editForm.addEventListener("submit", event => {
            event.preventDefault();
            const customer = document.getElementById(editFields.customerId);
            customer.value = customer.value.trim().toUpperCase();
            if (!editForm.reportValidity()) return;
            refreshPayouts();
            const payout = findPayout(editPayoutId);
            if (!payout || !canEdit(payout)) { editDialog.close(); notify("This record is no longer editable."); return; }
            const updates = Object.fromEntries(Object.entries(editFields).map(([key,id]) => [key,document.getElementById(id).value.trim()]));
            updates.amount = Number(updates.amount);
            if (!Number.isFinite(updates.amount) || updates.amount <= 0) return;
            const changes = Object.keys(updates).filter(key => updates[key] !== payout[key]);
            if (changes.length) {
                Object.assign(payout,updates);
                payout.history.push({status:payout.status,action:"edited",at:new Date().toISOString(),remark:"Payout details updated: "+changes.join(", ")+".",changedFields:changes});
                if (!savePayouts()) return;
            }
            editDialog.close(); notify(`${payout.id} details ${changes.length ? "updated" : "unchanged"}.`);
        });
        statusReason.addEventListener("input", () => statusReason.setCustomValidity(""));
        voidReason.addEventListener("input", () => voidReason.setCustomValidity(""));
        nextStatus.addEventListener("change", () => {
            statusReason.setCustomValidity("");
            reasonGroup.hidden = nextStatus.value !== "rejected";
            statusReason.required = nextStatus.value === "rejected";
        });

        statusForm.onsubmit = async event => {
            event.preventDefault();
            if (!statusForm.reportValidity()) return;
            refreshPayouts();
            const payout = findPayout(statusPayoutId);
            if (!payout || !allowedStatusChanges(payout.status).includes(nextStatus.value)) { statusDialog.close(); notify("This status change is no longer available."); return; }
            if (nextStatus.value === "rejected" && statusReason.value.trim().length < 5) {
                statusReason.setCustomValidity("Enter a rejection reason with at least five characters.");
                statusReason.reportValidity();
                return;
            }
            statusReason.setCustomValidity("");
            if (!window.confirm(`Change ${payout.id} status to ${titleCase(nextStatus.value)}?`)) return;
            const selectedStatus = nextStatus.value;
            if (selectedStatus === "completed" && payout.paymentMethod === "eMoney Wallet" &&
                    document.querySelector('meta[name="demo-staff"]')?.content === "true") {
                const button = statusForm.querySelector('[type="submit"]');
                if (button) button.disabled = true;
                try {
                    if (!payout.history?.[0]?.at) throw new Error("This record is missing its creation history. Create a new payout record before crediting it.");
                    const response = await fetch("/demo/payout-credit", {
                        method: "POST",
                        headers: { "Content-Type": "application/json",
                            [document.querySelector('meta[name="_csrf_header"]').content]: document.querySelector('meta[name="_csrf"]').content },
                        body: JSON.stringify({ reference: payout.id + ":" + payout.history[0].at,
                            payoutId: payout.id, customerId: payout.customerId, amount: Number(payout.amount) })
                    });
                    if (response.redirected || response.status === 401 || response.status === 403)
                        throw new Error("Your staff session ended or access was denied. Sign in again and check the payout before retrying.");
                    if (!response.headers.get("content-type")?.includes("application/json"))
                        throw new Error("The payout result could not be confirmed. Check its history before retrying.");
                    const data = await response.json();
                    if (!response.ok) throw new Error(data.message || "Demo credit failed. Please sign in as staff.");
                    payout.demoWalletCredit = true;
                    payout.transactionReference = data.id;
                } catch (error) {
                    statusDialog.close();
                    notify(error.message || "Could not connect to the demo wallet.");
                    return;
                } finally { if (button) button.disabled = false; }
            }
            const timestamp = new Date().toISOString();
            payout.status = selectedStatus;
            payout.history.push({ status: nextStatus.value, at: timestamp, remark: nextStatus.value === "rejected"
                ? `Rejected: ${statusReason.value.trim()}`
                : nextStatus.value === "completed" ? (payout.paymentMethod === "eMoney Wallet" ? "Simulated wallet credit completed. No real funds moved." : "Legacy payout marked completed in demo. No real funds moved.") : "Payout is being processed." });
            if (!savePayouts()) return;
            statusDialog.close();
            displayAdminPayouts();
            updateSummary();
            document.getElementById("payoutManagementNotice").textContent = `${payout.id} status changed to ${titleCase(payout.status)}.`;
            document.getElementById("payoutManagementNotice").hidden = false;
        };

        voidForm.addEventListener("submit", event => {
            event.preventDefault();
            const reason = voidReason.value.trim();
            voidReason.setCustomValidity(reason.length < 5 ? "Enter a cancellation reason with at least five characters." : "");
            if (!voidForm.reportValidity()) return;
            refreshPayouts();
            const payout = findPayout(voidPayoutId);
            if (!payout || !canCancel(payout)) { voidDialog.close(); notify("Only pending payouts can be cancelled."); return; }
            if (!window.confirm(`Cancel ${voidPayoutId}? The original record will be retained.`)) return;
            const timestamp = new Date().toISOString();
            payout.status = "cancelled";
            payout.cancelReason = reason;
            payout.cancelledAt = timestamp;
            payout.history.push({ status: "cancelled", at: timestamp, remark: `Cancelled: ${reason}` });
            if (!savePayouts()) return;
            voidDialog.close();
            displayAdminPayouts();
            updateSummary();
            document.getElementById("payoutManagementNotice").textContent = `${payout.id} was cancelled. The original payout record was retained.`;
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
            refreshPayouts();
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
            if (!form.reportValidity()) return;
            if (!window.confirm("Confirm recording this payout?")) return;
            refreshPayouts();
            const timestamp = new Date().toISOString();
            const payout = {
                id: generatePayoutId(),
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
                history: [{ status: "pending", at: timestamp, remark: "Payout registered. Awaiting processing." }]
            };
            payouts.push(payout);
            if (!savePayouts()) return;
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
