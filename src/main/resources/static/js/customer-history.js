const searchInput = document.getElementById("transactionSearch");
const statusFilter = document.getElementById("statusFilter");
const transactionTable = document.getElementById("transactionTable");
const noResults = document.getElementById("noResults");

if (searchInput && statusFilter && transactionTable && noResults) {
    const categoryTabs = document.querySelectorAll("[data-category]");
    const rows = transactionTable.querySelectorAll("tbody tr");
    let selectedCategory = "all";

    function filterTransactions() {
        const searchValue = searchInput.value.trim().replace(/^#/, "").toLowerCase();
        const selectedStatus = statusFilter.value;
        let visibleCount = 0;

        rows.forEach(row => {
            const matchesSearch = row.dataset.id.toLowerCase().includes(searchValue);
            const matchesCategory = selectedCategory === "all" || row.dataset.type === selectedCategory;
            const matchesStatus = selectedStatus === "all" || row.dataset.status === selectedStatus;
            const shouldShow = matchesSearch && matchesCategory && matchesStatus;

            row.hidden = !shouldShow;
            if (shouldShow) {
                visibleCount++;
            }
        });

        transactionTable.hidden = visibleCount === 0;
        noResults.hidden = visibleCount !== 0;
    }

    categoryTabs.forEach(tab => {
        tab.addEventListener("click", () => {
            selectedCategory = tab.dataset.category;
            categoryTabs.forEach(categoryTab => {
                const isSelected = categoryTab === tab;
                categoryTab.classList.toggle("is-active", isSelected);
                categoryTab.setAttribute("aria-pressed", String(isSelected));
            });
            filterTransactions();
        });
    });

    searchInput.addEventListener("input", filterTransactions);
    statusFilter.addEventListener("change", filterTransactions);

    const detailsDialog = document.getElementById("transactionDetails");
    const closeDialogButton = detailsDialog.querySelector("[data-close-dialog]");
    const timeline = document.getElementById("statusTimeline");
    let lastDetailsButton;

    const statusLabels = {
        pending: "Pending",
        processing: "Processing",
        completed: "Completed",
        cancelled: "Cancelled",
        voided: "Voided"
    };

    const timelineSteps = {
        pending: ["Transaction recorded", "Pending review"],
        processing: ["Transaction recorded", "Processing"],
        completed: ["Transaction recorded", "Processing", "Completed"],
        cancelled: ["Transaction recorded", "Cancelled"],
        voided: ["Transaction recorded", "Voided"]
    };

    function openTransactionDetails(row, button) {
        lastDetailsButton = button;

        document.getElementById("dialogTitle").textContent = `#${row.dataset.id}`;
        document.getElementById("detailCustomerId").textContent = row.dataset.customerId;
        document.getElementById("detailType").textContent = row.cells[1].textContent.trim();
        document.getElementById("detailAmount").textContent = row.cells[3].textContent.trim();
        document.getElementById("detailDate").textContent = row.dataset.date;
        document.getElementById("detailTime").textContent = row.dataset.time;

        const statusElement = document.getElementById("detailStatus");
        statusElement.textContent = statusLabels[row.dataset.status];
        statusElement.className = `status ${row.dataset.status}`;

        timeline.replaceChildren();
        timelineSteps[row.dataset.status].forEach((step, index, steps) => {
            const item = document.createElement("li");
            const title = document.createElement("strong");
            const timestamp = document.createElement("small");

            title.textContent = step;
            timestamp.textContent = index === 0
                ? `${row.dataset.date} · ${row.dataset.time}`
                : index === steps.length - 1
                    ? "Current status"
                    : "Previous step";
            item.append(title, timestamp);

            if (index === steps.length - 1) {
                item.classList.add("is-current");
                item.setAttribute("aria-current", "step");
            }
            timeline.append(item);
        });

        detailsDialog.showModal();
    }

    transactionTable.addEventListener("click", event => {
        const receiptButton = event.target.closest("[data-preview-receipt]");
        if (receiptButton) {
            const row = receiptButton.closest("tr");
            if (row && row.dataset.status === "completed") {
                window.EtiqaTransactionReceipts.openFromRow(row, receiptButton);
            }
            return;
        }

        const button = event.target.closest("[data-view-transaction]");
        if (button) {
            openTransactionDetails(button.closest("tr"), button);
        }
    });

    closeDialogButton.addEventListener("click", () => detailsDialog.close());
    detailsDialog.addEventListener("click", event => {
        if (event.target === detailsDialog) {
            detailsDialog.close();
        }
    });
    detailsDialog.addEventListener("close", () => {
        if (lastDetailsButton && lastDetailsButton.isConnected) {
            lastDetailsButton.focus();
        }
    });
}
