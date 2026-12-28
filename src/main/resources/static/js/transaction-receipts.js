(() => {
    const dialog = document.getElementById("receiptPreviewDialog");
    const feedback = document.getElementById("receiptFeedback");
    const downloadButton = dialog.querySelector("[data-download-receipt]");
    let activeReceipt;
    let lastTrigger;

    const customerNames = {
        CUS1001: "Alex Morgan",
        CUS1002: "Jamie Lee",
        CUST001: "Alex Morgan",
        CUST002: "Daniel Lee",
        CUST003: "Priya Tan",
        CUST004: "Jason Wong",
        CUST2048: "Alex Morgan"
    };

    const sampleReceiptRecords = {
        TXN1001: {
            customerId: "CUST2048",
            customerName: "Alex Morgan",
            type: "payout",
            amount: 500,
            date: "2026-12-04",
            time: "10:25",
            paymentMethod: "eMoney Wallet",
            completedAt: "2026-12-04T10:28:00"
        },
        TXN1004: {
            customerId: "CUST2048",
            customerName: "Alex Morgan",
            type: "payout",
            amount: 800,
            date: "2026-12-01",
            time: "12:05",
            paymentMethod: "eMoney Wallet",
            completedAt: "2026-12-01T12:12:00"
        },
        TXN1007: {
            customerId: "CUST2048",
            customerName: "Alex Morgan",
            type: "withdrawal",
            amount: 75,
            date: "2026-11-25",
            time: "15:05",
            paymentMethod: "Bank Transfer",
            completedAt: "2026-11-25T15:10:00"
        }
    };

    function transactionDateTime(date, time) {
        const value = /^\d{4}-\d{2}-\d{2}$/.test(date)
            ? `${date}T${time || "00:00"}`
            : `${date} ${time || ""}`.trim();
        const parsed = new Date(value);
        if (Number.isNaN(parsed.getTime())) {
            throw new Error(`Invalid transaction date: ${value}`);
        }
        return parsed;
    }

    function formatDateTime(value) {
        const parsed = value instanceof Date ? value : new Date(value);
        if (Number.isNaN(parsed.getTime())) {
            throw new Error(`Invalid receipt date: ${value}`);
        }
        return new Intl.DateTimeFormat("en-GB", {
            day: "2-digit",
            month: "short",
            year: "numeric",
            hour: "2-digit",
            minute: "2-digit",
            hour12: true
        }).format(parsed);
    }

    function completedAt(transaction, sample) {
        if (sample.completedAt) {
            return sample.completedAt;
        }
        if (transaction.completedAt) {
            return transaction.completedAt;
        }
        if (Array.isArray(transaction.history)) {
            const completedEvent = [...transaction.history]
                .reverse()
                .find(event => event.status === "completed" && event.at);
            if (completedEvent) {
                return completedEvent.at;
            }
        }
        if (transaction.lastUpdated) {
            return transaction.lastUpdated;
        }
        return transactionDateTime(transaction.date, transaction.time);
    }

    function createReceipt(transaction) {
        if (!transaction || transaction.status !== "completed") {
            return null;
        }

        const sample = sampleReceiptRecords[transaction.id] || {};
        const customerId = sample.customerId || transaction.customerId || "CUS1001";
        const transactionType = sample.type || transaction.type || "payout";
        const amount = Number(sample.amount !== undefined ? sample.amount : transaction.amount);
        if (!Number.isFinite(amount) || amount <= 0) {
            throw new Error(`Invalid amount for completed transaction ${transaction.id}.`);
        }

        const date = sample.date || transaction.date;
        const time = sample.time || transaction.time;
        const paymentMethods = {
            payout: "eMoney Wallet",
            withdrawal: "Bank Transfer",
            reinvestment: "eMoney Wallet"
        };
        const completionDate = completedAt(transaction, sample);

        return {
            receiptId: `RCP-${transaction.id}`,
            transactionId: transaction.id,
            customerName: sample.customerName || customerNames[customerId] || "Etiqa Customer",
            customerId,
            transactionType: transactionType.charAt(0).toUpperCase() + transactionType.slice(1),
            amount: Math.abs(amount),
            paymentMethod: sample.paymentMethod || paymentMethods[transactionType] || "Bank Transfer",
            transactionDate: formatDateTime(transactionDateTime(date, time)),
            completionDate: formatDateTime(completionDate),
            status: "COMPLETED"
        };
    }

    function updatePreview(receipt) {
        const values = {
            receiptId: receipt.receiptId,
            receiptTransactionId: receipt.transactionId,
            receiptCustomerName: receipt.customerName,
            receiptCustomerId: receipt.customerId,
            receiptTransactionType: receipt.transactionType,
            receiptAmount: `RM ${receipt.amount.toFixed(2)}`,
            receiptPaymentMethod: receipt.paymentMethod,
            receiptTransactionDate: receipt.transactionDate,
            receiptCompletionDate: receipt.completionDate,
            receiptTransactionStatus: receipt.status
        };

        Object.entries(values).forEach(([id, value]) => {
            document.getElementById(id).textContent = value;
        });
        feedback.textContent = "";
        feedback.classList.remove("is-error");
    }

    function openReceipt(transaction, trigger) {
        const receipt = createReceipt(transaction);
        if (!receipt) {
            return false;
        }
        activeReceipt = receipt;
        lastTrigger = trigger;
        updatePreview(receipt);
        dialog.showModal();
        return true;
    }

    function openFromRow(row, trigger) {
        const amountCell = row.querySelector(".amount");
        const amount = Number(amountCell.textContent.replace(/[^\d.]/g, ""));
        return openReceipt({
            id: row.dataset.id,
            type: row.dataset.type,
            amount,
            date: row.dataset.date,
            time: row.dataset.time,
            status: row.dataset.status,
            customerId: row.dataset.customerId,
            completedAt: row.dataset.completedAt
        }, trigger);
    }

    function drawReceiptField(pdf, label, value, x, y, width) {
        pdf.setFont("helvetica", "normal");
        pdf.setFontSize(8);
        pdf.setTextColor(112, 112, 112);
        pdf.text(label.toUpperCase(), x, y);
        pdf.setFont("helvetica", "bold");
        pdf.setFontSize(11);
        pdf.setTextColor(23, 23, 23);
        const lines = pdf.splitTextToSize(String(value), width);
        pdf.text(lines, x, y + 7);
    }

    function createPdf(receipt) {
        if (!window.jspdf || typeof window.jspdf.jsPDF !== "function") {
            feedback.textContent = "The local PDF library could not be loaded. Refresh this page and try again.";
            feedback.classList.add("is-error");
            return;
        }

        const PdfDocument = window.jspdf.jsPDF;
        const pdf = new PdfDocument({ orientation: "portrait", unit: "mm", format: "a4" });
        const pageWidth = pdf.internal.pageSize.getWidth();
        pdf.setProperties({
            title: `Payment Receipt ${receipt.transactionId}`,
            subject: `Etiqa eMoney receipt ${receipt.receiptId}`,
            creator: "Etiqa eMoney"
        });

        pdf.setFillColor(245, 196, 0);
        pdf.rect(0, 0, pageWidth, 48, "F");
        pdf.setTextColor(23, 23, 23);
        pdf.setFont("helvetica", "bold");
        pdf.setFontSize(21);
        pdf.text("eTiQa", 18, 20);
        pdf.setFont("helvetica", "normal");
        pdf.setFontSize(9);
        pdf.text("eMoney  |  Etiqa eMoney", 18, 28);
        pdf.setFont("helvetica", "bold");
        pdf.setFontSize(16);
        pdf.text("PAYMENT RECEIPT", pageWidth - 18, 20, { align: "right" });
        pdf.setFillColor(39, 115, 74);
        pdf.roundedRect(pageWidth - 56, 29, 38, 10, 4, 4, "F");
        pdf.setTextColor(255, 255, 255);
        pdf.setFontSize(8);
        pdf.text("COMPLETED", pageWidth - 37, 35.5, { align: "center" });

        pdf.setTextColor(23, 23, 23);
        pdf.setFont("helvetica", "bold");
        pdf.setFontSize(13);
        pdf.text("Transaction Information", 18, 65);
        pdf.setDrawColor(225, 225, 220);
        pdf.line(18, 71, pageWidth - 18, 71);

        const leftX = 18;
        const rightX = 109;
        const fieldWidth = 82;
        const rows = [
            [["Receipt ID", receipt.receiptId], ["Transaction ID", receipt.transactionId]],
            [["Customer Full Name", receipt.customerName], ["Customer ID", receipt.customerId]],
            [["Transaction Type", receipt.transactionType], ["Transaction Amount", `RM ${receipt.amount.toFixed(2)}`]],
            [["Payment Method", receipt.paymentMethod], ["Transaction Date", receipt.transactionDate]],
            [["Completion Date", receipt.completionDate], ["Transaction Status", receipt.status]]
        ];

        rows.forEach((row, index) => {
            const y = 82 + index * 31;
            drawReceiptField(pdf, row[0][0], row[0][1], leftX, y, fieldWidth);
            drawReceiptField(pdf, row[1][0], row[1][1], rightX, y, fieldWidth);
            pdf.setDrawColor(235, 235, 231);
            pdf.line(18, y + 20, pageWidth - 18, y + 20);
        });

        pdf.setDrawColor(245, 196, 0);
        pdf.setLineWidth(1);
        pdf.line(18, 252, pageWidth - 18, 252);
        pdf.setTextColor(23, 23, 23);
        pdf.setFont("helvetica", "bold");
        pdf.setFontSize(10);
        pdf.text("Thank you for choosing Etiqa eMoney.", pageWidth / 2, 265, { align: "center" });
        pdf.setFont("helvetica", "normal");
        pdf.setFontSize(8);
        pdf.setTextColor(112, 112, 112);
        pdf.text(
            "This is a computer-generated receipt and does not require a physical signature.",
            pageWidth / 2,
            273,
            { align: "center", maxWidth: pageWidth - 36 }
        );

        const safeTransactionId = receipt.transactionId.replace(/[^A-Za-z0-9._-]/g, "_");
        const filename = `Receipt_${safeTransactionId}.pdf`;
        pdf.save(filename);
        feedback.textContent = `Download started: ${filename}`;
        feedback.classList.remove("is-error");
    }

    dialog.querySelectorAll("[data-close-receipt]").forEach(button => {
        button.addEventListener("click", () => dialog.close());
    });
    dialog.addEventListener("click", event => {
        if (event.target === dialog) {
            dialog.close();
        }
    });
    dialog.addEventListener("close", () => {
        if (lastTrigger && lastTrigger.isConnected) {
            lastTrigger.focus();
        }
    });
    downloadButton.addEventListener("click", () => {
        if (activeReceipt) {
            createPdf(activeReceipt);
        }
    });

    window.EtiqaTransactionReceipts = {
        openFromRow,
        openForTransaction: openReceipt
    };
})();
