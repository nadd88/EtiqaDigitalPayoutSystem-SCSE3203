(() => {
    const storageKey = "etiqa-emoney-admin-transactions";
    const sampleTransactions = [
        {
            id: "TXN1001",
            customerId: "CUST2048",
            type: "payout",
            amount: 500,
            date: "2026-12-04",
            time: "10:25",
            status: "completed",
            description: "Monthly digital payout",
            createdAt: "2026-12-04T10:25:00",
            lastUpdated: "2026-12-04T10:28:00",
            voidReason: "",
            voidedAt: "",
            history: [
                { status: "pending", at: "2026-12-04T10:25:00", remark: "Transaction recorded." },
                { status: "completed", at: "2026-12-04T10:28:00", remark: "Sample payout marked completed." }
            ]
        },
        {
            id: "TXN1002",
            customerId: "CUST001",
            type: "withdrawal",
            amount: 200,
            date: "2026-12-03",
            time: "14:10",
            status: "pending",
            description: "Customer wallet withdrawal request",
            createdAt: "2026-12-03T14:10:00",
            lastUpdated: "2026-12-03T14:10:00",
            voidReason: "",
            voidedAt: "",
            history: [
                { status: "pending", at: "2026-12-03T14:10:00", remark: "Withdrawal record created; awaiting review." }
            ]
        },
        {
            id: "TXN1003",
            customerId: "CUST002",
            type: "reinvestment",
            amount: 150,
            date: "2026-12-02",
            time: "09:45",
            status: "processing",
            description: "Customer-directed reinvestment",
            createdAt: "2026-12-02T09:45:00",
            lastUpdated: "2026-12-02T09:52:00",
            voidReason: "",
            voidedAt: "",
            history: [
                { status: "pending", at: "2026-12-02T09:45:00", remark: "Reinvestment record created." },
                { status: "processing", at: "2026-12-02T09:52:00", remark: "Sample record moved to processing." }
            ]
        },
        {
            id: "TXN1004",
            customerId: "CUST2048",
            type: "payout",
            amount: 800,
            date: "2026-12-01",
            time: "12:05",
            status: "completed",
            description: "Approved customer payout",
            createdAt: "2026-12-01T12:05:00",
            lastUpdated: "2026-12-01T12:12:00",
            voidReason: "",
            voidedAt: "",
            history: [
                { status: "pending", at: "2026-12-01T12:05:00", remark: "Transaction recorded." },
                { status: "processing", at: "2026-12-01T12:08:00", remark: "Sample payout entered processing." },
                { status: "completed", at: "2026-12-01T12:12:00", remark: "Sample payout marked completed." }
            ]
        },
        {
            id: "TXN1005",
            customerId: "CUST004",
            type: "withdrawal",
            amount: 100,
            date: "2026-11-30",
            time: "11:20",
            status: "voided",
            description: "Duplicate withdrawal request",
            createdAt: "2026-11-30T11:20:00",
            lastUpdated: "2026-12-01T14:35:00",
            voidReason: "Duplicate withdrawal request",
            voidedAt: "2026-12-01T14:35:00",
            history: [
                { status: "pending", at: "2026-11-30T11:20:00", remark: "Withdrawal record created." },
                { status: "voided", at: "2026-12-01T14:35:00", remark: "Voided: Duplicate withdrawal request" }
            ]
        }
    ];

    function copySampleTransactions() {
        return sampleTransactions.map(transaction => ({
            ...transaction,
            history: transaction.history.map(entry => ({ ...entry }))
        }));
    }

    function loadTransactions() {
        const savedRecords = window.localStorage.getItem(storageKey);
        if (savedRecords === null) {
            const initialRecords = copySampleTransactions();
            window.localStorage.setItem(storageKey, JSON.stringify(initialRecords));
            return initialRecords;
        }

        const records = JSON.parse(savedRecords);
        if (!Array.isArray(records)) {
            throw new Error("Saved admin transaction data must be a list.");
        }
        return records;
    }

    const transactions = [...loadTransactions().filter(t => !t.integrated), ...(window.etiqaIntegratedTransactions || [])];

    function saveTransactions() {
        window.localStorage.setItem(storageKey, JSON.stringify(transactions.filter(t => !t.integrated)));
    }

    function showManagementNotice(message) {
        const notice = document.getElementById("managementNotice");
        if (notice) {
            notice.textContent = message;
            notice.hidden = false;
        }
    }

    function titleCase(value) {
        return value.charAt(0).toUpperCase() + value.slice(1);
    }

    function formatDate(value) {
        return new Date(`${value}T00:00:00`).toLocaleDateString("en-GB", {
            day: "2-digit",
            month: "short",
            year: "numeric"
        });
    }

    function formatTime(value) {
        return new Date(`1970-01-01T${value}:00`).toLocaleTimeString("en-GB", {
            hour: "numeric",
            minute: "2-digit"
        });
    }

    function formatTimestamp(value) {
        if (!value) {
            return "—";
        }
        return new Date(value).toLocaleString("en-GB", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "numeric",
            minute: "2-digit"
        });
    }

    function formatAmount(transaction) {
        const sign = transaction.type === "payout" ? "+" : "-";
        return `${sign} RM ${Number(transaction.amount).toFixed(2)}`;
    }

    function statusBadge(status) {
        const badge = document.createElement("span");
        badge.className = `status ${status}`;
        badge.textContent = titleCase(status);
        return badge;
    }

    function addCell(row, value, className) {
        const cell = document.createElement("td");
        cell.textContent = value;
        if (className) {
            cell.className = className;
        }
        row.append(cell);
        return cell;
    }

    function addStatusCell(row, status) {
        const cell = document.createElement("td");
        cell.append(statusBadge(status));
        row.append(cell);
    }

    function createActionButton(label, action, transactionId) {
        const button = document.createElement("button");
        button.type = "button";
        button.className = "admin-action-button";
        button.dataset.action = action;
        button.dataset.transactionId = transactionId;
        button.textContent = label;
        return button;
    }

    function displayRecentTransactions() {
        const body = document.getElementById("recentTransactionsBody");
        if (!body) {
            return;
        }

        const counts = {
            total: transactions.length,
            completed: 0,
            pending: 0,
            processing: 0,
            voided: 0
        };
        transactions.forEach(transaction => {
            if (Object.prototype.hasOwnProperty.call(counts, transaction.status)) {
                counts[transaction.status]++;
            }
        });
        Object.entries(counts).forEach(([key, count]) => {
            const value = document.querySelector(`[data-summary="${key}"]`);
            if (value) {
                value.textContent = String(count);
            }
        });

        const recent = [...transactions].sort((first, second) => {
            const firstDate = new Date(`${first.date}T${first.time}:00`);
            const secondDate = new Date(`${second.date}T${second.time}:00`);
            return secondDate - firstDate;
        }).slice(0, 5);

        body.replaceChildren();
        recent.forEach(transaction => {
            const row = document.createElement("tr");
            addCell(row, transaction.id);
            addCell(row, transaction.customerId);
            addCell(row, titleCase(transaction.type));
            addCell(row, formatAmount(transaction), transaction.type === "payout" ? "amount" : "amount negative");
            addCell(row, formatDate(transaction.date));
            addStatusCell(row, transaction.status);
            body.append(row);
        });

        const emptyState = document.getElementById("recentTransactionsEmpty");
        emptyState.hidden = recent.length !== 0;
    }

    function allowedStatusChanges(status) {
        if (status === "pending") {
            return ["processing", "completed", "cancelled"];
        }
        if (status === "processing") {
            return ["completed", "cancelled"];
        }
        return [];
    }

    function getAuditRemark(transaction) {
        if (transaction.status === "voided") {
            return `Voided: ${transaction.voidReason} (${formatTimestamp(transaction.voidedAt)})`;
        }
        const latestEntry = transaction.history[transaction.history.length - 1];
        return latestEntry ? latestEntry.remark : transaction.description;
    }

    function displayTransactions() {
        const body = document.getElementById("adminTransactionsBody");
        if (!body) {
            return;
        }

        const transactionSearch = document.getElementById("searchTransactionId").value.trim().toLowerCase();
        const customerSearch = document.getElementById("searchCustomerId").value.trim().toLowerCase();
        const typeFilter = document.getElementById("filterType").value;
        const statusFilter = document.getElementById("filterStatus").value;
        const dateFilter = document.getElementById("filterDate").value;
        const activeTab = document.querySelector("[data-category].is-active");
        const categoryFilter = activeTab ? activeTab.dataset.category : "all";

        const matches = transactions.filter(transaction => (
            transaction.id.toLowerCase().includes(transactionSearch)
            && transaction.customerId.toLowerCase().includes(customerSearch)
            && (categoryFilter === "all" || transaction.type === categoryFilter)
            && (typeFilter === "all" || transaction.type === typeFilter)
            && (statusFilter === "all" || transaction.status === statusFilter)
            && (!dateFilter || transaction.date === dateFilter)
        ));

        body.replaceChildren();
        matches.forEach(transaction => {
            const row = document.createElement("tr");
            addCell(row, transaction.id);
            addCell(row, transaction.customerId);
            addCell(row, titleCase(transaction.type));
            addCell(row, formatAmount(transaction), transaction.type === "payout" ? "amount" : "amount negative");
            addCell(row, `${formatDate(transaction.date)} · ${formatTime(transaction.time)}`);
            addStatusCell(row, transaction.status);

            const actionCell = document.createElement("td");
            const actions = document.createElement("div");
            actions.className = "admin-actions";
            actions.append(createActionButton("Details", "details", transaction.id));
            if (transaction.status === "completed") {
                actions.append(createActionButton("View Receipt", "receipt", transaction.id));
            }
            if (!transaction.integrated && allowedStatusChanges(transaction.status).length > 0) {
                actions.append(createActionButton("Update Status", "update", transaction.id));
            }
            if (!transaction.integrated && transaction.status !== "voided") {
                actions.append(createActionButton("Void", "void", transaction.id));
            }
            actionCell.append(actions);
            row.append(actionCell);
            body.append(row);
        });

        const emptyState = document.getElementById("transactionsEmpty");
        emptyState.hidden = matches.length !== 0;
    }

    function displayAuditHistory() {
        const body = document.getElementById("auditTransactionsBody");
        if (!body) {
            return;
        }

        const idSearch = document.getElementById("auditTransactionId").value.trim().toLowerCase();
        const customerSearch = document.getElementById("auditCustomerId").value.trim().toLowerCase();
        const typeFilter = document.getElementById("auditType").value;
        const statusFilter = document.getElementById("auditStatus").value;
        const matches = transactions.filter(transaction => (
            transaction.id.toLowerCase().includes(idSearch)
            && transaction.customerId.toLowerCase().includes(customerSearch)
            && (typeFilter === "all" || transaction.type === typeFilter)
            && (statusFilter === "all" || transaction.status === statusFilter)
        ));

        body.replaceChildren();
        matches.forEach(transaction => {
            const row = document.createElement("tr");
            addCell(row, transaction.id);
            addCell(row, transaction.customerId);
            addCell(row, titleCase(transaction.type));
            addCell(row, formatAmount(transaction), transaction.type === "payout" ? "amount" : "amount negative");
            addCell(row, formatDate(transaction.date));
            addStatusCell(row, transaction.status);
            addCell(row, formatTimestamp(transaction.lastUpdated));
            addCell(row, getAuditRemark(transaction), "audit-remark-cell");
            body.append(row);
        });

        document.getElementById("auditEmpty").hidden = matches.length !== 0;
    }

    function findTransaction(transactionId) {
        return transactions.find(transaction => transaction.id === transactionId);
    }

    function openDetails(transaction) {
        document.getElementById("transactionDetailsTitle").textContent = transaction.id;
        document.getElementById("detailsCustomerId").textContent = transaction.customerId;
        document.getElementById("detailsType").textContent = titleCase(transaction.type);
        document.getElementById("detailsAmount").textContent = formatAmount(transaction);
        document.getElementById("detailsDateTime").textContent =
            `${formatDate(transaction.date)} · ${formatTime(transaction.time)}`;

        const status = document.getElementById("detailsStatus");
        status.className = `status ${transaction.status}`;
        status.textContent = titleCase(transaction.status);
        document.getElementById("detailsLastUpdated").textContent = formatTimestamp(transaction.lastUpdated);
        document.getElementById("detailsDescription").textContent = transaction.description || "—";

        const voidReasonRow = document.getElementById("detailsVoidReasonRow");
        voidReasonRow.hidden = transaction.status !== "voided";
        document.getElementById("detailsVoidReason").textContent = transaction.voidReason || "";

        const history = document.getElementById("detailsHistory");
        history.replaceChildren();
        transaction.history.forEach(entry => {
            const item = document.createElement("li");
            const statusName = document.createElement("strong");
            const timestamp = document.createElement("small");
            const remark = document.createElement("span");
            statusName.textContent = titleCase(entry.status);
            timestamp.textContent = formatTimestamp(entry.at);
            remark.textContent = entry.remark;
            item.append(statusName, timestamp, remark);
            history.append(item);
        });

        document.getElementById("transactionDetailsDialog").showModal();
    }

    function updateTransactionStatus(transaction, newStatus, remark) {
        const timestamp = new Date().toISOString();
        transaction.status = newStatus;
        transaction.lastUpdated = timestamp;
        transaction.history.push({
            status: newStatus,
            at: timestamp,
            remark
        });
        saveTransactions();
        displayTransactions();
        displayRecentTransactions();
        displayAuditHistory();
    }

    function initializeManagementPage() {
        const tableBody = document.getElementById("adminTransactionsBody");
        if (!tableBody) {
            return;
        }

        const filterIds = ["searchTransactionId", "searchCustomerId", "filterType", "filterStatus", "filterDate"];
        filterIds.forEach(id => {
            const control = document.getElementById(id);
            control.addEventListener(control.tagName === "SELECT" ? "change" : "input", displayTransactions);
        });

        document.querySelectorAll("[data-category]").forEach(tab => {
            tab.addEventListener("click", () => {
                document.querySelectorAll("[data-category]").forEach(categoryTab => {
                    const selected = categoryTab === tab;
                    categoryTab.classList.toggle("is-active", selected);
                    categoryTab.setAttribute("aria-pressed", String(selected));
                });
                displayTransactions();
            });
        });

        let statusTargetId = "";
        let voidTargetId = "";
        const statusDialog = document.getElementById("statusUpdateDialog");
        const statusForm = document.getElementById("statusUpdateForm");
        const nextStatus = document.getElementById("nextStatus");
        const voidDialog = document.getElementById("voidTransactionDialog");
        const voidForm = document.getElementById("voidTransactionForm");
        const voidReason = document.getElementById("voidReason");

        nextStatus.addEventListener("change", () => nextStatus.setCustomValidity(""));
        voidReason.addEventListener("input", () => {
            voidReason.setCustomValidity(
                voidReason.value.trim().length < 5
                    ? "Enter a void reason with at least five non-space characters."
                    : ""
            );
        });

        tableBody.addEventListener("click", event => {
            const button = event.target.closest("[data-action]");
            if (!button) {
                return;
            }

            const transaction = findTransaction(button.dataset.transactionId);
            if (!transaction) {
                return;
            }

            if (button.dataset.action === "details") {
                openDetails(transaction);
            } else if (button.dataset.action === "receipt" && transaction.status === "completed") {
                window.EtiqaTransactionReceipts.openForTransaction(transaction, button);
            } else if (button.dataset.action === "update") {
                statusTargetId = transaction.id;
                document.getElementById("statusUpdateTransactionId").textContent =
                    `${transaction.id} is currently ${titleCase(transaction.status)}.`;
                nextStatus.replaceChildren();
                const placeholder = document.createElement("option");
                placeholder.value = "";
                placeholder.textContent = "Select a status";
                nextStatus.append(placeholder);
                allowedStatusChanges(transaction.status).forEach(status => {
                    const option = document.createElement("option");
                    option.value = status;
                    option.textContent = titleCase(status);
                    nextStatus.append(option);
                });
                statusDialog.showModal();
            } else if (button.dataset.action === "void") {
                voidTargetId = transaction.id;
                voidReason.value = "";
                voidReason.setCustomValidity("");
                document.getElementById("voidTransactionMessage").textContent =
                    `Confirm that ${transaction.id} should be marked Voided.`;
                voidDialog.showModal();
            }
        });

        statusForm.addEventListener("submit", event => {
            event.preventDefault();
            const transaction = findTransaction(statusTargetId);
            if (!transaction) {
                statusDialog.close();
                showManagementNotice("The selected transaction could not be found; no status was changed.");
                return;
            }
            if (!allowedStatusChanges(transaction.status).includes(nextStatus.value)) {
                nextStatus.setCustomValidity("Choose a status that is allowed for this transaction.");
            }
            if (!statusForm.reportValidity()) {
                return;
            }
            updateTransactionStatus(
                transaction,
                nextStatus.value,
                `Status changed to ${titleCase(nextStatus.value)} in the frontend prototype.`
            );
            statusDialog.close();
        });

        voidForm.addEventListener("submit", event => {
            event.preventDefault();
            const reason = voidReason.value.trim();
            voidReason.setCustomValidity(
                reason.length < 5
                    ? "Enter a void reason with at least five non-space characters."
                    : ""
            );
            if (!voidForm.reportValidity()) {
                return;
            }
            const transaction = findTransaction(voidTargetId);
            if (!transaction || transaction.status === "voided") {
                voidDialog.close();
                showManagementNotice("The transaction could not be voided; no record was changed.");
                return;
            }

            const timestamp = new Date().toISOString();
            transaction.status = "voided";
            transaction.voidReason = reason;
            transaction.voidedAt = timestamp;
            transaction.lastUpdated = timestamp;
            transaction.history.push({
                status: "voided",
                at: timestamp,
                remark: `Voided: ${reason}`
            });
            saveTransactions();
            displayTransactions();
            displayRecentTransactions();
            displayAuditHistory();
            voidDialog.close();
            showManagementNotice(`${transaction.id} is now Voided. The original record has been retained in Audit History.`);
        });

        const noticeId = new URLSearchParams(window.location.search).get("created");
        if (noticeId) {
            showManagementNotice(`${noticeId} was added to the sample transaction records.`);
        }

        displayTransactions();
    }

    function initializeRecordPage() {
        const form = document.getElementById("recordTransactionForm");
        if (!form) {
            return;
        }

        const customerId = document.getElementById("customerId");
        const type = document.getElementById("transactionType");
        const amount = document.getElementById("transactionAmount");
        const date = document.getElementById("transactionDate");
        const time = document.getElementById("transactionTime");
        const description = document.getElementById("transactionDescription");
        const reviewDialog = document.getElementById("recordReviewDialog");
        const successNotice = document.getElementById("recordSuccess");

        const now = new Date();
        const localDate = new Date(now.getTime() - now.getTimezoneOffset() * 60000)
            .toISOString()
            .slice(0, 10);
        date.value = localDate;
        time.value = `${String(now.getHours()).padStart(2, "0")}:${String(now.getMinutes()).padStart(2, "0")}`;

        amount.addEventListener("input", () => {
            amount.setCustomValidity(
                Number(amount.value) <= 0
                    ? "Enter an amount greater than zero."
                    : ""
            );
        });

        form.addEventListener("submit", event => {
            event.preventDefault();
            customerId.value = customerId.value.trim().toUpperCase();
            amount.dispatchEvent(new Event("input"));

            if (!form.reportValidity()) {
                return;
            }

            const formData = {
                customerId: customerId.value,
                type: type.value,
                amount: Number(amount.value),
                date: date.value,
                time: time.value,
                description: description.value.trim() || "No additional remarks"
            };

            document.getElementById("reviewCustomerId").textContent = formData.customerId;
            document.getElementById("reviewType").textContent = titleCase(formData.type);
            document.getElementById("reviewAmount").textContent =
                `${formData.type === "payout" ? "+" : "-"} RM ${formData.amount.toFixed(2)}`;
            document.getElementById("reviewDateTime").textContent =
                `${formatDate(formData.date)} · ${formatTime(formData.time)}`;
            document.getElementById("reviewDescription").textContent = formData.description;
            reviewDialog.showModal();
        });

        document.getElementById("confirmRecordButton").addEventListener("click", () => {
            const transactionIdNumber = transactions.reduce((highest, transaction) => {
                const number = Number(transaction.id.replace(/^TXN/, ""));
                return Number.isFinite(number) ? Math.max(highest, number) : highest;
            }, 1000) + 1;
            const transactionId = `TXN${String(transactionIdNumber).padStart(4, "0")}`;
            const timestamp = new Date().toISOString();
            const newTransaction = {
                id: transactionId,
                customerId: customerId.value,
                type: type.value,
                amount: Number(amount.value),
                date: date.value,
                time: time.value,
                status: "pending",
                description: description.value.trim() || "No additional remarks",
                createdAt: timestamp,
                lastUpdated: timestamp,
                voidReason: "",
                voidedAt: "",
                history: [
                    {
                        status: "pending",
                        at: timestamp,
                        remark: "Transaction recorded by admin in the frontend prototype."
                    }
                ]
            };
            transactions.push(newTransaction);
            saveTransactions();
            reviewDialog.close();
            form.reset();

            const notice = document.getElementById("recordSuccess");
            notice.replaceChildren();
            notice.append(document.createTextNode(`${transactionId} was recorded as Pending. `));
            const link = document.createElement("a");
            link.href = "/transactions/admin/manage?created=" + encodeURIComponent(transactionId);
            link.textContent = "View in Transactions";
            notice.append(link);
            notice.hidden = false;
        });
    }

    function initializeAuditPage() {
        const body = document.getElementById("auditTransactionsBody");
        if (!body) {
            return;
        }

        ["auditTransactionId", "auditCustomerId", "auditType", "auditStatus"].forEach(id => {
            const control = document.getElementById(id);
            control.addEventListener(control.tagName === "SELECT" ? "change" : "input", displayAuditHistory);
        });
        displayAuditHistory();
    }

    document.querySelectorAll("[data-close-dialog]").forEach(button => {
        button.addEventListener("click", () => button.closest("dialog").close());
    });
    document.querySelectorAll("dialog:not(.receipt-dialog)").forEach(dialog => {
        dialog.addEventListener("click", event => {
            if (event.target === dialog) {
                dialog.close();
            }
        });
    });

    displayRecentTransactions();
    initializeManagementPage();
    initializeRecordPage();
    initializeAuditPage();
})();
