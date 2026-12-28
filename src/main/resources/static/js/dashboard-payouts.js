(() => {
    const update = () => {
        const amount = window.EtiqaPayoutDemo.load().filter(p => p.customerId === "CUS1001" && ["pending", "processing"].includes(p.status)).reduce((n,p) => n + Number(p.amount),0);
        document.getElementById("dashboardPendingPayouts").textContent = "RM " + amount.toLocaleString("en-MY",{minimumFractionDigits:2,maximumFractionDigits:2});
    };
    update();
    window.addEventListener("storage",update);
})();
