// Unit tests use a fake DOM/storage only; they do not control a browser.
const fs = require('node:fs');
const vm = require('node:vm');
const assert = require('node:assert/strict');
const path = require('node:path');
const root = path.resolve(__dirname, '../../..');
const script = name => fs.readFileSync(path.join(root, 'src/main/resources/static/js', name), 'utf8');
function fixture(initial = null) {
    let raw = initial, readsBlocked = false, writesBlocked = false, writes = 0;
    const elements = new Map();
    const parent = {prepend(element) { elements.set(element.id, element); }};
    const context = {structuredClone, document: {
        body: parent, querySelector: () => parent, getElementById: id => elements.get(id),
        createElement: () => ({setAttribute() {}, remove() {elements.delete(this.id);}})
    }, localStorage: {
        getItem() {if (readsBlocked) throw Error('blocked'); return raw;},
        setItem(key, value) {if (writesBlocked) throw Error('quota'); raw = value; writes++;}
    }};
    context.window = context;
    vm.createContext(context, {codeGeneration: {strings: false, wasm: false}});
    vm.runInContext(script('browser-record-store.js'), context);
    return {context, elements, raw: () => raw, writes: () => writes,
        replace: value => {raw = value;}, blockRead: () => {readsBlocked = true;},
        blockWrite: () => {writesBlocked = true;}};
}
function payout(f) {
    vm.runInContext(script('payout-demo-store.js'), f.context);
    return f.context.EtiqaPayoutDemo;
}
let f = fixture(), store = payout(f), records = store.load();
assert.equal(records.length, 5);
assert.equal(f.writes(), 1);
records[0].remarks = '<img src=x onerror=alert(1)>';
assert.equal(store.save(records), true);
assert.equal(store.load()[0].remarks, records[0].remarks);
records[0].amount = 99;
f.blockWrite();
assert.equal(store.save(records), false);
assert.equal(records[0].amount, 1500, 'failed saves restore the last persisted state');
assert.ok([...f.elements.values()][0].textContent.includes('not saved'));
assert.ok(![...f.elements.values()][0].textContent.includes('<img'));

for (const invalid of ['{broken', '[null]', '[{}]', '{"not":"array"}']) {
    f = fixture(invalid); store = payout(f);
    assert.equal(store.load().length, 0);
    assert.equal(store.save([]), false);
    assert.equal(f.raw(), invalid, 'damaged originals must not be overwritten');
    assert.equal(f.writes(), 0);
    f.replace('[]');
    assert.equal(store.load().length, 0, 'a valid empty list must not be reseeded');
    assert.equal(store.save([]), true, 'reading repaired data enables saving');
    assert.equal(f.elements.size, 0);
}
f = fixture(); f.blockRead(); store = payout(f);
assert.equal(store.load().length, 0);
assert.equal(store.save([]), false);
assert.equal(f.writes(), 0);
f = fixture(); f.blockWrite(); store = payout(f);
assert.equal(store.load().length, 5, 'seed records remain readable when initial persistence fails');
assert.equal(store.save([]), false);
f = fixture(); store = payout(f); records = store.load();
const changed = structuredClone(records); changed[0].amount = 321;
f.replace(JSON.stringify(changed)); records[0].amount = 789;
assert.equal(store.save(records), false, 'a stale tab must not overwrite a newer save');
assert.equal(JSON.parse(f.raw())[0].amount, 321);
assert.equal(store.load()[0].amount, 321);
assert.equal(store.save(store.load()), true);
for (const mutate of [r => r.push(structuredClone(r[0])), r => r[0].amount = '1500',
    r => r[0].date = '2026-02-31', r => r[0].time = '25:00',
    r => r[0].history = [null], r => r[0].customerId = null]) {
    const bad = store.load(); mutate(bad);
    const before = f.raw(); assert.equal(store.save(bad), false); assert.equal(f.raw(), before);
}
console.log('Browser record storage: validation, blocked/quota failures, rollback, repair and stale-tab protection passed.');

// Exercise the real record-form handlers, including their failed-save UI branches.
function recordForm(kind) {
    const f = fixture();
    let failWrite = false;
    const setItem = f.context.localStorage.setItem;
    f.context.localStorage.setItem = (key, value) => {
        if (failWrite) throw Error('quota');
        setItem(key, value);
    };
    const ids = kind === 'payout' ? [
        'recordPayoutForm','payoutCustomerId','payoutType','payoutAmount','payoutDate','payoutTime',
        'paymentMethod','paymentReference','payoutRemarks','recordPayoutReviewDialog','confirmRecordPayout',
        'reviewPayoutId','reviewPayoutCustomer','reviewPayoutType','reviewPayoutAmount','reviewPayoutDate',
        'reviewPayoutMethod','reviewPayoutReference','reviewPayoutRemarks','recordPayoutSuccess'
    ] : [
        'recordTransactionForm','customerId','transactionType','transactionAmount','transactionDate','transactionTime',
        'transactionDescription','recordReviewDialog','recordSuccess','reviewCustomerId','reviewType',
        'reviewAmount','reviewDateTime','reviewDescription','confirmRecordButton'
    ];
    const elements = new Map();
    for (const id of ids) elements.set(id, {
        value: '', dataset: {}, events: {}, textContent: '', children: [], hidden: true, resets: 0,
        addEventListener(name, callback) { this.events[name] = callback; },
        dispatchEvent(event) { this.events[event.type]?.(event); },
        setCustomValidity() {}, reportValidity() {return true;},
        reset() {this.resets++;}, showModal() {this.open = true;}, close() {this.open = false;},
        replaceChildren() {this.children = [];}, append(...children) {this.children.push(...children);}
    });
    const previousGet = f.context.document.getElementById;
    f.context.document.getElementById = id => elements.get(id) || previousGet(id) || null;
    f.context.document.querySelectorAll = () => [];
    f.context.document.createTextNode = text => ({textContent: text});
    f.context.Event = class {constructor(type) {this.type = type;}};
    f.context.confirm = () => true;
    f.context.URLSearchParams = URLSearchParams;
    f.context.location = {search: ''};
    const get = id => elements.get(id);
    if (kind === 'payout') payout(f);
    else f.context.etiqaIntegratedTransactions = [{id:'TXN9000', integrated:true}];
    vm.runInContext(script(kind === 'payout' ? 'admin-payouts.js' : 'admin-transactions.js'), f.context);
    const form = get(kind === 'payout' ? 'recordPayoutForm' : 'recordTransactionForm');
    const dialog = get(kind === 'payout' ? 'recordPayoutReviewDialog' : 'recordReviewDialog');
    const success = get(kind === 'payout' ? 'recordPayoutSuccess' : 'recordSuccess');
    const button = get(kind === 'payout' ? 'confirmRecordPayout' : 'confirmRecordButton');
    get(kind === 'payout' ? 'payoutCustomerId' : 'customerId').value = 'CUS1001';
    get(kind === 'payout' ? 'payoutType' : 'transactionType').value = kind === 'payout' ? 'Insurance Claim' : 'payout';
    get(kind === 'payout' ? 'payoutAmount' : 'transactionAmount').value = '20.50';
    if (kind === 'payout') get('paymentMethod').value = 'eMoney Wallet';
    form.events.submit({preventDefault(){}});
    assert.equal(dialog.open, true);
    failWrite = true;
    button.events.click();
    assert.equal(dialog.open, true, kind + ': keep review open on failure');
    assert.equal(form.resets, 0, kind + ': keep entered values on failure');
    assert.equal(success.hidden, true, kind + ': do not claim success');
    assert.equal(JSON.parse(f.raw()).length, 5);
    failWrite = false;
    button.events.click();
    assert.equal(dialog.open, false);
    assert.equal(form.resets, 1);
    assert.equal(success.hidden, false);
    const saved = JSON.parse(f.raw());
    assert.equal(saved.length, 6, kind + ': retry must not duplicate unsaved records');
    assert.ok(saved.every(record => !record.integrated));
    if (kind === 'transaction') assert.equal(saved[5].id, 'TXN9001', 'failed saves must retain integrated records in memory');
}
recordForm('payout');
recordForm('transaction');
console.log('Actual payout/transaction record handlers retain forms, suppress false success and safely retry failed writes.');
