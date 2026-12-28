(() => {
    const customerId = "CUS1001"; // Fixed fictional customer for Phase 1, not authentication.
    const storageKey = "etiqa-emoney-payouts";
    const $ = id => document.getElementById(id);
    const titleCase = value => value ? value.charAt(0).toUpperCase() + value.slice(1) : "";
    const formatDate = value => value ? new Date(value+"T00:00:00").toLocaleDateString("en-GB",{day:"2-digit",month:"short",year:"numeric"}) : "Not recorded";
    const formatTime = value => value ? new Date("1970-01-01T"+value+":00").toLocaleTimeString("en-GB",{hour:"2-digit",minute:"2-digit"}) : "";
    const formatTimestamp = value => {
        const date = new Date(value || "");
        return Number.isNaN(date.getTime()) ? "Not recorded" : date.toLocaleString("en-GB",{day:"2-digit",month:"short",year:"numeric",hour:"2-digit",minute:"2-digit"});
    };
    const money = amount => "RM "+Number(amount).toLocaleString("en-MY",{minimumFractionDigits:2,maximumFractionDigits:2});
    const isWallet = payout => payout.paymentMethod === "eMoney Wallet";
    const isClosed = status => ["cancelled","rejected","voided"].includes(status);
    const historyOf = payout => Array.isArray(payout.history) ? payout.history : [];
    const ownPayouts = () => window.EtiqaPayoutDemo.load().filter(p => p.customerId === customerId);
    let payouts = ownPayouts(), selectedId = null;
    function setText(id,text){ $(id).textContent = text; }
    function setStatus(id,status) {
        const el=$(id); el.className="status "+status; el.textContent=titleCase(status);
    }
    function updateSummary(){
        const active=payouts.filter(p=>["pending","processing"].includes(p.status) && isWallet(p));
        const completed=payouts.filter(p=>p.status==="completed" && isWallet(p));
        const total=records=>records.reduce((sum,p)=>sum+Number(p.amount),0);
        const values={total:money(total(payouts)),awaiting:money(total(active)),awaitingCount:active.length+" active wallet payout"+(active.length===1?"":"s"),credited:money(total(completed))};
        document.querySelectorAll("[data-customer-summary]").forEach(el=>el.textContent=values[el.dataset.customerSummary]);
    }
    function displayPayouts(){
        const search=$("customerPayoutSearch").value.trim().toLowerCase(), status=$("customerPayoutStatus").value;
        const matches=payouts.filter(p=>[p.id,p.type,p.paymentReference].some(v=>String(v||"").toLowerCase().includes(search))&&(status==="all"||p.status===status)).sort((a,b)=>(b.date+"T"+b.time).localeCompare(a.date+"T"+a.time)||b.id.localeCompare(a.id));
        const body=$("customerPayoutsBody");body.replaceChildren();
        const add=(row,label,value,cls)=>{const td=document.createElement("td");td.dataset.label=label;td.textContent=value;if(cls)td.className=cls;row.append(td);return td;};
        for(const payout of matches){
            const row=document.createElement("tr");
            add(row,"Payout ID",payout.id,"payout-id-cell");
            add(row,"Payout type",payout.type);
            add(row,"Payout date",formatDate(payout.date));
            add(row,"Amount",money(payout.amount),"amount");
            add(row,"Payment method",payout.paymentMethod);
            const statusCell=add(row,"Status","");const badge=document.createElement("span");badge.className="status "+payout.status;badge.textContent=titleCase(payout.status);statusCell.append(badge);
            const action=add(row,"Action","","payout-action-cell");const button=document.createElement("button");button.type="button";button.className="view-link";button.dataset.viewPayout=payout.id;button.textContent="Track payout";button.setAttribute("aria-label","Track payout "+payout.id);action.append(button);body.append(row);
        }
        $("customerPayoutEmpty").hidden=matches.length!==0;
        setText("customerPayoutCount",matches.length+" of "+payouts.length+" payout"+(payouts.length===1?"":"s")+" shown");
        updateSummary();
    }
    function renderProgress(payout){
        const events=historyOf(payout).filter(e=>e.action!=="edited"), status=payout.status, closed=isClosed(status);
        const eventFor=state=>events.find(e=>e.status===state);
        const processing=!!eventFor("processing")||["processing","completed"].includes(status);
        const completed=status==="completed";
        const stageDefs=[
            {name:"Created",state:"pending",desc:"Payout registered",reached:true,active:status==="pending"},
            {name:"Processing",state:"processing",desc:isWallet(payout)?"Wallet credit processing":"Payment processing",reached:processing,active:status==="processing"},
            {name:"Completed",state:"completed",desc:isWallet(payout)?"Wallet credit recorded":"Payment recorded",reached:completed,active:false}
        ];
        const list=$("customerPayoutProgress");list.replaceChildren();
        for(const stage of stageDefs){
            const item=document.createElement("li");
            const kind=stage.active?"current":stage.reached?"done":closed?"stopped":"waiting";
            item.className="payout-step "+kind;item.dataset.stage=stage.state;
            if(stage.active)item.setAttribute("aria-current","step");
            const mark=document.createElement("span");mark.className="payout-step-mark";mark.setAttribute("aria-hidden","true");mark.textContent=kind==="done"?"\u2713":kind==="current"?"\u25CF":kind==="stopped"?"\u2013":"";
            const label=document.createElement("strong");label.textContent=stage.name;
            const desc=document.createElement("span");desc.className="payout-step-description";desc.textContent=stage.desc;
            const date=document.createElement("small");date.className="payout-step-date";
            date.textContent=stage.reached?(eventFor(stage.state)?formatTimestamp(eventFor(stage.state).at):"Time not recorded"):closed?"Not reached":"Pending";
            item.append(mark,label,desc,date);list.append(item);
        }
        setText("customerProgressLabel",closed?titleCase(status):completed?"Complete":status==="processing"?"Step 2 of 3":"Step 1 of 3");
        const notes={pending:"Your payout has been registered and is awaiting processing.",processing:isWallet(payout)?"Your payout is being processed for wallet credit.":"Your payout is being processed.",completed:isWallet(payout)?"The wallet credit is marked completed in this demo.":"The payment is marked completed in this demo.",cancelled:"This payout was cancelled. Processing has stopped.",rejected:"This payout was rejected. Processing has stopped.",voided:"This legacy payout was voided. Processing has stopped."};
        const note=$("customerProgressNote");note.className="payout-progress-note "+(closed?"is-closed":completed?"is-complete":"");note.textContent=notes[status]||"Status unavailable.";
    }
    function renderCredit(payout){
        const wallet=isWallet(payout),status=payout.status;
        setText("customerCreditDestination",payout.paymentMethod||"Not recorded");
        const label=wallet?({pending:"Awaiting credit",processing:"Credit in progress",completed:"Credit recorded",cancelled:"Cancelled",rejected:"Rejected",voided:"Voided"}[status]||"Unknown"):titleCase(status);
        setText("customerCreditStatus",label);
        $("customerCreditStatus").className="payout-credit-status "+status;
        setText("customerCreditNote",wallet?(status==="completed"?(payout.demoWalletCredit?"Simulated credit added to your linked demo wallet.":"Historical sample record; no additional wallet credit is created."):isClosed(status)?"No new wallet credit is initiated by this closed payout.":"Funds become available in the demo wallet after staff complete processing."):"Legacy payment method. This record is not a wallet credit.");
    }
    function renderDetails(payout){
        setText("customerPayoutDetailsTitle",payout.id);
        setText("customerHeroAmount",money(payout.amount));setText("customerHeroType",payout.type);
        setStatus("customerHeroStatus",payout.status);setStatus("customerDetailStatus",payout.status);
        const history=historyOf(payout),latest=history.at(-1);
        setText("customerHeroUpdated",latest?"Updated: "+formatTimestamp(latest.at):"Update time not recorded");
        setText("customerDetailType",payout.type);setText("customerDetailAmount",money(payout.amount));
        setText("customerDetailDate",formatDate(payout.date)+" · "+formatTime(payout.time));
        setText("customerDetailMethod",payout.paymentMethod);setText("customerDetailReference",payout.paymentReference||"Not assigned");
        setText("customerDetailRemarks",payout.remarks||"No additional remarks");
        $("customerVoidReasonRow").hidden=!["voided","cancelled"].includes(payout.status);
        setText("customerDetailVoidReason",payout.cancelReason||payout.voidReason||"No reason recorded");
        renderProgress(payout);renderCredit(payout);
        const list=$("customerPayoutHistory");list.replaceChildren();
        for(const [index,entry] of history.entries()){
            const item=document.createElement("li");if(index===history.length-1)item.className="is-current";
            const name=document.createElement("strong");name.textContent=entry.action==="edited"?"Details updated":titleCase(entry.status);
            const timestamp=document.createElement("small");timestamp.textContent=formatTimestamp(entry.at);
            const remark=document.createElement("span");remark.textContent=entry.remark||"";
            item.append(name,timestamp,remark);list.append(item);
        }
    }
    function refresh(){
        payouts=ownPayouts();displayPayouts();
        if(selectedId&&$("customerPayoutDetails").open){
            const payout=payouts.find(p=>p.id===selectedId);
            if(payout)renderDetails(payout);else $("customerPayoutDetails").close();
        }
    }
    $("customerPayoutSearch").addEventListener("input",displayPayouts);
    $("customerPayoutStatus").addEventListener("change",displayPayouts);
    $("customerPayoutsBody").addEventListener("click",event=>{
        const button=event.target.closest("[data-view-payout]");if(!button)return;
        payouts=ownPayouts();const payout=payouts.find(p=>p.id===button.dataset.viewPayout);
        if(payout){selectedId=payout.id;renderDetails(payout);$("customerPayoutDetails").showModal();}
    });
    document.querySelectorAll("[data-close-customer-payout]").forEach(button=>button.addEventListener("click",()=>button.closest("dialog").close()));
    const dialog=$("customerPayoutDetails");
    dialog.addEventListener("click",event=>{if(event.target===dialog)dialog.close();});
    dialog.addEventListener("close",()=>{selectedId=null;});
    window.addEventListener("storage",event=>{if(event.key===storageKey||event.key===null)refresh();});
    window.addEventListener("focus",refresh);
    document.addEventListener("visibilitychange",()=>{if(!document.hidden)refresh();});
    displayPayouts();
})();
