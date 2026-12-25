// Classroom fixtures only. Use a trusted server for real authentication and storage.
(function (global) {
    'use strict';
    const KEY = 'banking_demo_v2';
    const SESSION = 'banking_session';
    const TRANSFER_ERROR_MESSAGE = 'Transfer failed: Check status, balance, or transfer limit ($1,000.00)';
    const DENIAL = 'Transaction denied: Credit score below 600 threshold for high-value requests.';
    const LIMIT = 100000;
    const MAX = 100000000000000;
    const roles = {
        'ACC-1001': ['client', 'ab12'], 'ACC-1002': ['client', 'Pass9999'],
        'ACC-1003': ['client', '1234'], 'ACC-1004': ['client', '1234'],
        'ACC-2001': ['client', '1234'], 'ACC-9000': ['admin', 'Admin123']
    };
    var DEFAULT_ACCOUNTS = [
        { accountNumber: 'ACC-1001', ownerName: 'Alice Johnson', balance: 1000.00, status: 'Verified' },
        { accountNumber: 'ACC-1002', ownerName: 'Bob Smith', balance: 1000.00, status: 'Suspended' },
        { accountNumber: 'ACC-1003', ownerName: 'Carol White', balance: 1000.00, status: 'Closed' },
        { accountNumber: 'ACC-2001', ownerName: 'David Lee', balance: 500.00, status: 'Verified' },
        { accountNumber: 'ACC-1004', ownerName: 'Eve Adams', balance: 1000.00, status: 'Unverified' }
    ];


    function initialState() {
        return {accounts: DEFAULT_ACCOUNTS.map(a => ({...a, score: a.accountNumber === 'ACC-2001' ? 599 : 700})),
            audit: [], totals: {}, history: []};
    }

    function validMoney(n) {
        return Number.isFinite(n) && n >= 0 && n <= MAX / 100 && cents(n) / 100 === n;
    }
    function cents(n) { return Math.round(n * 100); }
    function formatCurrency(n) { return '$' + n.toFixed(2); }
    function known(id) {
        return DEFAULT_ACCOUNTS.some(a => a.accountNumber === id);
    }
    function validEntry(t) {
        return t && Number.isFinite(Date.parse(t.time)) && known(t.accountNumber) &&
            validMoney(t.amount) && t.amount > 0 && validMoney(t.balanceAfter) &&
            (['Deposit','Withdrawal'].includes(t.type) ? t.targetAccount == null :
             ['Transfer sent','Transfer received'].includes(t.type) && known(t.targetAccount));
    }
    function validAudit(t) {
        if (!t || !Number.isFinite(Date.parse(t.time)) || !known(t.id) ||
            !Object.hasOwn(transitions,t.from) || typeof t.trigger !== 'string') return false;
        const after = next(t.from,t.trigger);
        return t.allowed === !!after && t.to === (after || t.from);
    }
    function state() {
        const raw = localStorage.getItem(KEY);
        if (raw === null) return initialState();
        const data = JSON.parse(raw);
        if (!Array.isArray(data.accounts) || data.accounts.length !== DEFAULT_ACCOUNTS.length ||
            !DEFAULT_ACCOUNTS.every(a => data.accounts.some(b => b.accountNumber === a.accountNumber &&
                b.ownerName === a.ownerName && validMoney(b.balance) &&
                ['Verified','Unverified','Suspended','Closed'].includes(b.status) &&
                Number.isInteger(b.score) && b.score >= 300 && b.score <= 850)) ||
            !Array.isArray(data.audit) || !Array.isArray(data.history) ||
            !data.history.every(validEntry) ||
            !data.audit.every(validAudit) ||
            !data.totals || Array.isArray(data.totals) || typeof data.totals !== 'object' ||
            !Object.keys(data.totals).every(k => /^\d{4}\|\d{1,2}\|\d{1,2}\|ACC-\d{4}$/.test(k) && known(k.split('|')[3])) ||
            !Object.values(data.totals).every(n => Number.isInteger(n) && n >= 0 && n <= LIMIT)) {
            throw new Error('Invalid demo records');
        }
        return data;
    }
    function commit(data) { localStorage.setItem(KEY, JSON.stringify(data)); }
    function update(action) {
        const perform = () => {
            try { return action(); }
            catch (err) { return {ok:false,message:'Cannot update demo storage. Check saved data.'}; }
        };
        return navigator.locks ? navigator.locks.request(KEY, perform) : Promise.resolve(perform());
    }
    function logout() { sessionStorage.removeItem(SESSION); }
    function current() { return sessionStorage.getItem(SESSION); }
    function hasRole(role) { return roles[current()]?.[0] === role; }
    function login(id,password,role) {
        logout();
        if (roles[id]?.[0] !== role || roles[id][1] !== password) return false;
        state();
        sessionStorage.setItem(SESSION,id);
        return true;
    }
    function guard(role) {
        if (hasRole(role)) return true;
        location.replace('login.html');
        return false;
    }
    function todayKey(id) {
        const d = new Date();
        return [d.getFullYear(),d.getMonth()+1,d.getDate(),id].join('|');
    }
    function parseAmount(input) {
        const raw = String(input).trim();
        if (!/^-?[0-9]+([.][0-9]+)?$/.test(raw))
            return {error:'Invalid amount. Please enter a valid positive number.'};
        if (Number(raw) <= 0) return {error:'Amount must be greater than zero.'};
        if (!/^[0-9]+([.][0-9]{1,2})?$/.test(raw))
            return {error:'Amount cannot have more than 2 decimal places.'};
        if (!validMoney(Number(raw))) return {error:'Amount exceeds the supported range.'};
        return {value:cents(Number(raw))};
    }
    const transitions = {
        Unverified: {AdminVerify:'Verified',AdminReject:'Closed'},
        Verified: {Violation:'Suspended',AdminClose:'Closed'},
        Suspended: {Appeal:'Verified',AdminClose:'Closed'},
        Closed: {}
    };
    function next(status,trigger) {
        return Object.hasOwn(transitions[status],trigger) ? transitions[status][trigger] : null;
    }
    function transitionStatus(id,trigger) {
        if (!hasRole('admin')) return {ok:false};
        const data = state();
        const acc = data.accounts.find(a => a.accountNumber === id);
        if (!acc) return {ok:false};
        const after = next(acc.status,trigger);
        data.audit.unshift({time:new Date().toISOString(),id,trigger,from:acc.status,to:after || acc.status,allowed:!!after});
        if (after) acc.status = after;
        commit(data);
        return {ok:!!after};
    }
    function transact(type,id,input,destination) {
        const data = state();
        const source = data.accounts.find(a => a.accountNumber === id);
        const fail = message => ({ok:false,message});
        const transfer = type === 'Transfer';
        if (!hasRole('client') || id !== current() || source?.status !== 'Verified')
            return fail(transfer ? TRANSFER_ERROR_MESSAGE : 'Operation not allowed.');
        const parsed = parseAmount(input);
        if (parsed.error) return fail(transfer && Number(input) <= 0 ? TRANSFER_ERROR_MESSAGE : parsed.error);
        const amount = parsed.value;
        const key = todayKey(id);
        const used = data.totals[key] || 0;
        let target;
        if (transfer) {
            const dest = String(destination || '').trim();
            if (!dest) return fail('Target account number is required for transfer.');
            if (!/^ACC-[0-9]{4}$/.test(dest)) return fail('Invalid format. Expected format: ACC-XXXX.');
            target = data.accounts.find(a => a.accountNumber === dest);
            if (!target) return fail('Target account not found.');
            if (target === source || target.status !== 'Verified' || used + amount > LIMIT ||
                cents(target.balance) + amount > MAX) return fail(TRANSFER_ERROR_MESSAGE);
        }
        if (type !== 'Deposit' && type !== 'Loan' && amount > cents(source.balance))
            return fail(transfer ? TRANSFER_ERROR_MESSAGE : 'Insufficient balance for withdrawal.');
        if (type !== 'Deposit' && amount > 50000 && source.score < 600) return fail(DENIAL);
        if (type === 'Loan') return {ok:true,message:'Loan eligible'};
        const total = cents(source.balance) + (type === 'Deposit' ? amount : -amount);
        if (total > MAX) return fail('Balance exceeds the supported range.');
        source.balance = total / 100;
        const record = (acc,label,other) => data.history.unshift({
            accountNumber:acc.accountNumber,type:label,targetAccount:other,
            amount:amount / 100,balanceAfter:acc.balance,time:new Date().toISOString()
        });
        record(source, transfer ? 'Transfer sent' : type, target?.accountNumber);
        if (transfer) {
            target.balance = (cents(target.balance) + amount) / 100;
            data.totals[key] = used + amount;
            record(target,'Transfer received',id);
        }
        commit(data);
        return {ok:true,message:type + ' successful. New balance: ' + formatCurrency(source.balance)};
    }
    global.BankStore = {
        login, logout, guard, formatCurrency,
        getActiveAccountNumber:current,
        loadAccounts:() => state().accounts.filter(a => hasRole('admin') || a.accountNumber === current()),
        findAccount:(accounts,id) => accounts.find(a => a.accountNumber === id),
        getStatement:id => state().history.filter(t => id === current() && t.accountNumber === id),
        getAuditLog:() => hasRole('admin') ? state().audit : [],
        getRemainingDailyTransferLimit:id => (LIMIT - (state().totals[todayKey(id)] || 0)) / 100,
        canTransition:next,
        transitionStatus:(id,event) => update(() => transitionStatus(id,event)),
        deposit:(id,n) => update(() => transact('Deposit',id,n)),
        withdraw:(id,n) => update(() => transact('Withdrawal',id,n)),
        transfer:(id,target,n) => update(() => transact('Transfer',id,n,target)),
        loan:(id,n) => update(() => transact('Loan',id,n)),
        onStoreChange:fn => window.addEventListener('storage',e => { if (!e.key || e.key === KEY) fn(); })
    };
    document.querySelectorAll('a[href="login.html"]').forEach(a => a.addEventListener('click',logout));
    window.addEventListener('pageshow',e => { if (e.persisted) location.reload(); });
    window.addEventListener('error',() => {
        const box = document.getElementById('errorMsg') || document.getElementById('error');
        if (box) box.textContent = 'Cannot load demo data. Check browser storage.';
    });
})(window);
