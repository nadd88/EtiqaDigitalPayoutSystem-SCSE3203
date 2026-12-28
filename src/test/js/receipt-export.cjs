// Pure JavaScript unit test with a fake DOM; no browser or real downloads are controlled.
const fs = require('node:fs');
const path = require('node:path');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const root = path.resolve(__dirname, '../../..');
const vendor = JSON.parse(fs.readFileSync(path.join(root,'config/vendor-dependencies.json'),'utf8')).find(p=>p.name==='jspdf');
const elements = new Map();
function element(id) {
    if (!elements.has(id)) elements.set(id, {textContent:'', events:{}, style:{}, classList:{add(){},remove(){}},
        addEventListener(name,callback){this.events[name]=callback;}, querySelectorAll(){return[];},
        showModal(){this.open=true;},close(){this.open=false;},setAttribute(){}});
    return elements.get(id);
}
const dialog=element('receiptPreviewDialog');
const download=element('download');
dialog.querySelector=()=>download;
const sandbox={console, setTimeout, clearTimeout, Blob, TextEncoder, TextDecoder,
    navigator:{userAgent:'Receipt unit test'},
    document:{getElementById:element,createElement:()=>element('created'),createElementNS:()=>element('created-ns')},
    atob:s=>Buffer.from(s,'base64').toString('binary'),btoa:s=>Buffer.from(s,'binary').toString('base64')};
sandbox.window=sandbox; sandbox.self=sandbox;
const context=vm.createContext(sandbox,{codeGeneration:{strings:false,wasm:false}});
vm.runInContext(fs.readFileSync(path.join(root,`src/main/resources/static/vendor/jspdf-${vendor.version}.umd.min.js`),'utf8'),context);
assert.equal(sandbox.jspdf.jsPDF.version,vendor.version);
const ActualPdf=sandbox.jspdf.jsPDF;
let saved;
sandbox.jspdf.jsPDF=function(options){ const pdf=new ActualPdf(options);pdf.save=name=>{saved={name,bytes:Buffer.from(pdf.output('arraybuffer'))};}; return pdf; };
vm.runInContext(fs.readFileSync(path.join(root,'src/main/resources/static/js/transaction-receipts.js'),'utf8'),context);
assert.equal(sandbox.EtiqaTransactionReceipts.openForTransaction({id:'WITHDRAWAL-WD-9',customerId:'CUS1001',type:'withdrawal',amount:250,date:'2026-12-20',time:'10:30',status:'completed',lastUpdated:'2026-12-20T10:35:00'},null),true);
assert.equal(element('receiptCustomerName').textContent,'Alex Morgan');
assert.equal(element('receiptAmount').textContent,'RM 250.00');
download.events.click();
assert.equal(saved.name,'Receipt_WITHDRAWAL-WD-9.pdf');
assert.ok(saved.bytes.toString('ascii',0,5)==='%PDF-');
assert.ok(saved.bytes.includes(Buffer.from('PAYMENT RECEIPT')));
assert.equal(sandbox.EtiqaTransactionReceipts.openForTransaction({status:'pending'},null),false);
const data='[{"id":"PAYOUT-TEST","history":[]}]';
sandbox.document.getElementById=id=>id==='integratedTransactionData'?{textContent:data}:element(id);
vm.runInContext(fs.readFileSync(path.join(root,'src/main/resources/static/js/admin-bootstrap.js'),'utf8'),context);
assert.equal(JSON.stringify(sandbox.etiqaIntegratedTransactions),data);
console.log('Receipt PDF export and inert admin JSON bootstrap passed with dynamic code generation disabled.');
