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
