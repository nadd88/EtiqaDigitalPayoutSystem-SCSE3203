(() => {
    const data = document.getElementById("integratedTransactionData");
    window.etiqaIntegratedTransactions = data ? JSON.parse(data.textContent) : [];
})();
