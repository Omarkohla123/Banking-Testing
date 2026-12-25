/* Shared Banking Store (Member 4)
 * Uses localStorage so login.html, dashboard.html, and admin.html share one
 * synchronized source of truth with real-time cross-tab updates.
 *
 * Keys are backward-compatible with Member 3's dashboard.html:
 *   - banking_accounts
 *   - active_account
 * Additional keys for full lifecycle, daily limits, statements, and audit trail:
 *   - banking_audit_log
 *   - banking_daily_transfers
 *   - banking_transactions
 */
(function (global) {
    'use strict';

    var STORAGE_KEY = 'banking_accounts';
    var ACTIVE_KEY = 'active_account';
    var AUDIT_KEY = 'banking_audit_log';
    var DAILY_TRANSFER_KEY = 'banking_daily_transfers';
    var HISTORY_KEY = 'banking_transactions';

    var TRANSFER_LIMIT_CENTS = 100000; // $1,000.00
    var ACCOUNT_ID_REGEX = /^ACC-\d{4}$/;
    var AMOUNT_REGEX = /^\d+(\.\d{1,2})?$/;
    var SIGNED_NUMERIC_REGEX = /^-?\d+(\.\d+)?$/;

    var TRANSFER_ERROR_MESSAGE =
        'Transfer failed: Check status, balance, or transfer limit ($1,000.00)';

    var DEFAULT_ACCOUNTS = [
        { accountNumber: 'ACC-1001', ownerName: 'Alice Johnson', balance: 1000.00, status: 'Verified' },
        { accountNumber: 'ACC-1002', ownerName: 'Bob Smith', balance: 1000.00, status: 'Suspended' },
        { accountNumber: 'ACC-1003', ownerName: 'Carol White', balance: 1000.00, status: 'Closed' },
        { accountNumber: 'ACC-2001', ownerName: 'David Lee', balance: 500.00, status: 'Verified' },
        { accountNumber: 'ACC-1004', ownerName: 'Eve Adams', balance: 1000.00, status: 'Unverified' }
    ];

    function clone(obj) {
        return JSON.parse(JSON.stringify(obj));
    }

    function toCents(amount) {
        return Math.round(Number(amount) * 100);
    }

    function fromCents(cents) {
        return Math.round(cents) / 100;
    }

    function formatCurrency(val) {
        return '$' + Number(val).toFixed(2);
    }

    function todayKey() {
        var now = new Date();
        var m = String(now.getMonth() + 1).padStart(2, '0');
        var d = String(now.getDate()).padStart(2, '0');
        return now.getFullYear() + '-' + m + '-' + d;
    }

    function readJson(key, fallback) {
        try {
            var raw = localStorage.getItem(key);
            if (raw) {
                return JSON.parse(raw);
            }
        } catch (e) {
            // Fall through to fallback
        }
        return fallback;
    }

    function loadAccounts() {
        var parsed = readJson(STORAGE_KEY, null);
        if (Array.isArray(parsed) && parsed.length > 0) {
            return parsed;
        }
        var defaults = clone(DEFAULT_ACCOUNTS);
        localStorage.setItem(STORAGE_KEY, JSON.stringify(defaults));
        return defaults;
    }

    function saveAccounts(accounts) {
        localStorage.setItem(STORAGE_KEY, JSON.stringify(accounts));
    }

    function findAccount(accounts, accountNumber) {
        if (!accountNumber) return null;
        return accounts.find(function (a) { return a.accountNumber === accountNumber; }) || null;
    }

    function getAccount(accountNumber) {
        return findAccount(loadAccounts(), accountNumber);
    }

    function setActiveAccount(accountNumber) {
        var accounts = loadAccounts();
        if (!findAccount(accounts, accountNumber)) {
            return false;
        }
        localStorage.setItem(ACTIVE_KEY, accountNumber);
        return true;
    }

    function getActiveAccountNumber(accounts) {
        var list = accounts || loadAccounts();
        var params = new URLSearchParams(window.location.search);
        var fromQuery = params.get('account');
        // Validate query parameter against existing accounts to prevent poisoning active_account
        if (fromQuery && findAccount(list, fromQuery)) {
            localStorage.setItem(ACTIVE_KEY, fromQuery);
            return fromQuery;
        }
        var stored = localStorage.getItem(ACTIVE_KEY);
        if (stored && findAccount(list, stored)) {
            return stored;
        }
        return list[0].accountNumber;
    }

    function parseAmount(rawValue) {
        var raw = String(rawValue === null || rawValue === undefined ? '' : rawValue).trim();
        if (raw === '' || !SIGNED_NUMERIC_REGEX.test(raw)) {
            return { ok: false, error: 'Invalid amount. Please enter a valid positive number.' };
        }
        var num = Number(raw);
        if (isNaN(num) || !isFinite(num) || num <= 0) {
            return { ok: false, error: 'Amount must be greater than zero.' };
        }
        if (!AMOUNT_REGEX.test(raw)) {
            return { ok: false, error: 'Amount cannot have more than 2 decimal places.' };
        }
        return { ok: true, value: fromCents(toCents(raw)), cents: toCents(raw) };
    }

    function getDailyTransferMap() {
        var map = readJson(DAILY_TRANSFER_KEY, {});
        return map && typeof map === 'object' ? map : {};
    }

    function getDailyTransferredCents(accountNumber) {
        var map = getDailyTransferMap();
        var key = todayKey() + '|' + accountNumber;
        return Number(map[key] || 0);
    }

    function addDailyTransferredCents(accountNumber, cents) {
        var map = getDailyTransferMap();
        var key = todayKey() + '|' + accountNumber;
        map[key] = Number(map[key] || 0) + cents;
        localStorage.setItem(DAILY_TRANSFER_KEY, JSON.stringify(map));
    }

    function getRemainingDailyTransferLimit(accountNumber) {
        var used = getDailyTransferredCents(accountNumber);
        var remaining = TRANSFER_LIMIT_CENTS - used;
        return fromCents(remaining > 0 ? remaining : 0);
    }

    function getAuditLog() {
        var log = readJson(AUDIT_KEY, []);
        return Array.isArray(log) ? log : [];
    }

    function appendAudit(entry) {
        var log = getAuditLog();
        log.unshift({
            timestamp: new Date().toISOString(),
            accountNumber: entry.accountNumber,
            trigger: entry.trigger,
            fromStatus: entry.fromStatus,
            toStatus: entry.toStatus,
            allowed: Boolean(entry.allowed),
            note: entry.note || ''
        });
        localStorage.setItem(AUDIT_KEY, JSON.stringify(log.slice(0, 200)));
    }

    function getTransactions() {
        var list = readJson(HISTORY_KEY, []);
        return Array.isArray(list) ? list : [];
    }

    function getStatement(accountNumber) {
        return getTransactions().filter(function (tx) {
            return tx.accountNumber === accountNumber || tx.targetAccount === accountNumber;
        });
    }

    function appendTransaction(tx) {
        var list = getTransactions();
        list.unshift({
            timestamp: new Date().toISOString(),
            type: tx.type,
            accountNumber: tx.accountNumber,
            targetAccount: tx.targetAccount || null,
            amount: fromCents(tx.cents),
            balanceAfter: tx.balanceAfter
        });
        localStorage.setItem(HISTORY_KEY, JSON.stringify(list.slice(0, 200)));
    }

    /* State Transition Matrix (Guidelines Section 3)
     * Supports spec triggers (AdminVerify, AdminReject, Violation, AdminClose, Appeal)
     * and legacy aliases (Verify, AdminAction). Closed is strictly terminal.
     */
    function resolveTargetStatus(currentStatus, trigger) {
        if (!currentStatus || !trigger || currentStatus === 'Closed') {
            return null;
        }
        switch (trigger) {
            case 'AdminVerify':
            case 'Verify':
                return currentStatus === 'Unverified' ? 'Verified' : null;
            case 'AdminReject':
                return currentStatus === 'Unverified' ? 'Closed' : null;
            case 'Violation':
                return currentStatus === 'Verified' ? 'Suspended' : null;
            case 'AdminClose':
                return (currentStatus === 'Verified' || currentStatus === 'Suspended') ? 'Closed' : null;
            case 'AdminAction':
                return (currentStatus === 'Unverified' || currentStatus === 'Verified' || currentStatus === 'Suspended')
                    ? 'Closed'
                    : null;
            case 'Appeal':
                return currentStatus === 'Suspended' ? 'Verified' : null;
            default:
                return null;
        }
    }

    function canTransition(currentStatus, trigger) {
        return resolveTargetStatus(currentStatus, trigger) !== null;
    }

    function transitionStatus(accountNumber, trigger, note) {
        var accounts = loadAccounts();
        var acc = findAccount(accounts, accountNumber);
        if (!acc) {
            appendAudit({
                accountNumber: accountNumber,
                trigger: trigger,
                fromStatus: 'Unknown',
                toStatus: 'Unknown',
                allowed: false,
                note: 'Account not found.'
            });
            return { ok: false, message: 'Account not found.' };
        }
        var targetStatus = resolveTargetStatus(acc.status, trigger);
        if (!targetStatus) {
            appendAudit({
                accountNumber: acc.accountNumber,
                trigger: trigger,
                fromStatus: acc.status,
                toStatus: acc.status,
                allowed: false,
                note: note || 'Illegal state transition blocked.'
            });
            return {
                ok: false,
                message: 'Illegal transition: cannot apply "' + trigger + '" when status is "' + acc.status + '".'
            };
        }
        var previousStatus = acc.status;
        acc.status = targetStatus;
        saveAccounts(accounts);
        appendAudit({
            accountNumber: acc.accountNumber,
            trigger: trigger,
            fromStatus: previousStatus,
            toStatus: targetStatus,
            allowed: true,
            note: note || ''
        });
        return {
            ok: true,
            message: acc.accountNumber + ' transitioned from ' + previousStatus + ' to ' + targetStatus + '.',
            account: clone(acc)
        };
    }

    function deposit(accountNumber, rawAmount) {
        var accounts = loadAccounts();
        var acc = findAccount(accounts, accountNumber);
        if (!acc) {
            return { ok: false, message: 'Account not found.' };
        }
        if (acc.status === 'Closed' || acc.status === 'Unverified') {
            return { ok: false, message: 'Deposit is not allowed on a ' + acc.status + ' account.' };
        }
        var parsed = parseAmount(rawAmount);
        if (!parsed.ok) {
            return { ok: false, message: parsed.error };
        }
        acc.balance = fromCents(toCents(acc.balance) + parsed.cents);
        saveAccounts(accounts);
        appendTransaction({
            type: 'Deposit',
            accountNumber: acc.accountNumber,
            cents: parsed.cents,
            balanceAfter: acc.balance
        });
        return {
            ok: true,
            message: 'Deposit successful. New balance: ' + formatCurrency(acc.balance),
            account: clone(acc)
        };
    }

    function withdraw(accountNumber, rawAmount) {
        var accounts = loadAccounts();
        var acc = findAccount(accounts, accountNumber);
        if (!acc) {
            return { ok: false, message: 'Account not found.' };
        }
        if (acc.status === 'Closed' || acc.status === 'Suspended' || acc.status === 'Unverified') {
            return { ok: false, message: 'Withdrawal is not allowed on a ' + acc.status + ' account.' };
        }
        var parsed = parseAmount(rawAmount);
        if (!parsed.ok) {
            return { ok: false, message: parsed.error };
        }
        if (parsed.cents > toCents(acc.balance)) {
            return { ok: false, message: 'Insufficient balance for withdrawal.' };
        }
        acc.balance = fromCents(toCents(acc.balance) - parsed.cents);
        saveAccounts(accounts);
        appendTransaction({
            type: 'Withdraw',
            accountNumber: acc.accountNumber,
            cents: parsed.cents,
            balanceAfter: acc.balance
        });
        return {
            ok: true,
            message: 'Withdrawal successful. New balance: ' + formatCurrency(acc.balance),
            account: clone(acc)
        };
    }

    function transfer(sourceAccNo, targetAccNo, rawAmount) {
        var accounts = loadAccounts();
        var source = findAccount(accounts, sourceAccNo);
        if (!source) {
            return { ok: false, message: 'Account not found.', reason: 'source_not_found' };
        }
        if (source.status !== 'Verified') {
            return { ok: false, message: TRANSFER_ERROR_MESSAGE, reason: 'source_status' };
        }
        var parsed = parseAmount(rawAmount);
        if (!parsed.ok) {
            return { ok: false, message: parsed.error, reason: 'invalid_amount' };
        }
        var targetNum = String(targetAccNo || '').trim();
        if (targetNum === '') {
            return { ok: false, message: 'Target account number is required for transfer.', reason: 'target_blank' };
        }
        if (!ACCOUNT_ID_REGEX.test(targetNum)) {
            return { ok: false, message: 'Invalid format. Expected format: ACC-XXXX.', reason: 'target_format' };
        }
        if (targetNum === source.accountNumber) {
            return { ok: false, message: TRANSFER_ERROR_MESSAGE, reason: 'self_transfer' };
        }
        var target = findAccount(accounts, targetNum);
        if (!target) {
            return { ok: false, message: 'Target account not found.', reason: 'target_not_found' };
        }
        if (target.status === 'Closed' || target.status === 'Unverified') {
            return { ok: false, message: TRANSFER_ERROR_MESSAGE, reason: 'target_status' };
        }
        var usedToday = getDailyTransferredCents(source.accountNumber);
        if (parsed.cents > TRANSFER_LIMIT_CENTS || (usedToday + parsed.cents) > TRANSFER_LIMIT_CENTS) {
            return { ok: false, message: TRANSFER_ERROR_MESSAGE, reason: 'daily_limit' };
        }
        if (parsed.cents > toCents(source.balance)) {
            return { ok: false, message: TRANSFER_ERROR_MESSAGE, reason: 'insufficient_balance' };
        }

        source.balance = fromCents(toCents(source.balance) - parsed.cents);
        target.balance = fromCents(toCents(target.balance) + parsed.cents);
        saveAccounts(accounts);
        addDailyTransferredCents(source.accountNumber, parsed.cents);
        appendTransaction({
            type: 'Transfer',
            accountNumber: source.accountNumber,
            targetAccount: target.accountNumber,
            cents: parsed.cents,
            balanceAfter: source.balance
        });
        return {
            ok: true,
            message: 'Transfer successful to ' + targetNum + '. New balance: ' + formatCurrency(source.balance),
            account: clone(source),
            targetAccount: clone(target)
        };
    }

    function onStoreChange(callback) {
        var keys = [STORAGE_KEY, ACTIVE_KEY, AUDIT_KEY, DAILY_TRANSFER_KEY, HISTORY_KEY];
        window.addEventListener('storage', function (e) {
            if (!e.key || keys.indexOf(e.key) !== -1) {
                callback(e);
            }
        });
    }

    function resetStore() {
        localStorage.removeItem(STORAGE_KEY);
        localStorage.removeItem(ACTIVE_KEY);
        localStorage.removeItem(AUDIT_KEY);
        localStorage.removeItem(DAILY_TRANSFER_KEY);
        localStorage.removeItem(HISTORY_KEY);
    }

    global.BankStore = {
        STORAGE_KEY: STORAGE_KEY,
        ACTIVE_KEY: ACTIVE_KEY,
        AUDIT_KEY: AUDIT_KEY,
        DAILY_TRANSFER_KEY: DAILY_TRANSFER_KEY,
        HISTORY_KEY: HISTORY_KEY,
        TRANSFER_LIMIT: fromCents(TRANSFER_LIMIT_CENTS),
        TRANSFER_ERROR_MESSAGE: TRANSFER_ERROR_MESSAGE,
        DEFAULT_ACCOUNTS: clone(DEFAULT_ACCOUNTS),
        formatCurrency: formatCurrency,
        loadAccounts: loadAccounts,
        saveAccounts: saveAccounts,
        findAccount: findAccount,
        getAccount: getAccount,
        setActiveAccount: setActiveAccount,
        getActiveAccountNumber: getActiveAccountNumber,
        parseAmount: parseAmount,
        getDailyTransferred: function (accountNumber) {
            return fromCents(getDailyTransferredCents(accountNumber));
        },
        getRemainingDailyTransferLimit: getRemainingDailyTransferLimit,
        getAuditLog: getAuditLog,
        getStatement: getStatement,
        canTransition: canTransition,
        transitionStatus: transitionStatus,
        deposit: deposit,
        withdraw: withdraw,
        transfer: transfer,
        onStoreChange: onStoreChange,
        resetStore: resetStore
    };
})(window);
