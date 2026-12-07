// Phase 1 only: shared fictional records, stored in this browser, not a financial ledger.
(() => {
 const key = "etiqa-emoney-payouts";
 const seed = [
  {id:"PAY1001",customerId:"CUS1001",type:"Insurance Claim",amount:1500,date:"2026-12-04",time:"10:25",paymentMethod:"eMoney Wallet",paymentReference:"EM-1001",remarks:"Approved insurance claim.",status:"completed",history:[{status:"pending",at:"2026-12-04T10:25:00",remark:"Payout record created."},{status:"processing",at:"2026-12-04T11:10:00",remark:"Wallet credit processing (demo)."},{status:"completed",at:"2026-12-04T12:05:00",remark:"Simulated wallet credit completed."}]},
  {id:"PAY1002",customerId:"CUS1002",type:"Maturity Benefit",amount:2300,date:"2026-12-03",time:"14:10",paymentMethod:"eMoney Wallet",paymentReference:"",remarks:"Policy maturity benefit.",status:"processing",history:[{status:"pending",at:"2026-12-03T14:10:00",remark:"Payout record created."},{status:"processing",at:"2026-12-03T15:20:00",remark:"Wallet credit processing (demo)."}]},
  {id:"PAY1003",customerId:"CUS1001",type:"Cashback",amount:450,date:"2026-12-02",time:"09:45",paymentMethod:"eMoney Wallet",paymentReference:"",remarks:"Cashback entitlement.",status:"pending",history:[{status:"pending",at:"2026-12-02T09:45:00",remark:"Payout awaiting review."}]},
  {id:"PAY1004",customerId:"CUS1003",type:"Refund",amount:800,date:"2026-12-01",time:"12:05",paymentMethod:"eMoney Wallet",paymentReference:"",remarks:"Refund request requires review.",status:"rejected",history:[{status:"pending",at:"2026-12-01T12:05:00",remark:"Payout record created."},{status:"rejected",at:"2026-12-01T13:15:00",remark:"Rejected: incomplete supporting documents."}]},
  {id:"PAY1005",customerId:"CUS1004",type:"Surplus Sharing",amount:3200,date:"2026-11-28",time:"11:35",paymentMethod:"eMoney Wallet",paymentReference:"EM-1005",remarks:"Surplus distribution.",status:"completed",history:[{status:"pending",at:"2026-11-28T11:35:00",remark:"Payout record created."},{status:"processing",at:"2026-11-28T12:20:00",remark:"Wallet credit processing (demo)."},{status:"completed",at:"2026-11-28T15:00:00",remark:"Simulated wallet credit completed."}]}
];
 function load() {
   const saved = localStorage.getItem(key);
   if (saved !== null) {
     try { const data = JSON.parse(saved); if (Array.isArray(data)) return data; } catch { /* keep original storage until a deliberate save */ }
   }
   const data = structuredClone(seed);
   if (saved === null) localStorage.setItem(key, JSON.stringify(data));
   return data;
 }
 window.EtiqaPayoutDemo = Object.freeze({load, save: records => localStorage.setItem(key, JSON.stringify(records))});
})();
