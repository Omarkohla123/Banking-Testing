package banking;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class RevisionTest {
    private static Account account(double balance) {
        return new Account("ACC-1001", balance, "Verified");
    }

    @Test void centsAndRegistration() {
        Account a = account(.30);
        assertFalse(a.deposit(-.01));
        assertFalse(a.withdraw(-.01));
        assertFalse(a.withdraw(0));
        assertTrue(a.withdraw(.01));
        assertTrue(a.deposit(.01));
        assertTrue(a.withdraw(.10));
        assertTrue(a.withdraw(.20));
        assertEquals(0,a.getBalance());
        assertFalse(a.deposit(.001));
        assertFalse(a.withdraw(.001));
        assertFalse(a.deposit(1e307));
        assertFalse(account(Account.MAX_BALANCE).deposit(.01));
        assertThrows(IllegalArgumentException.class,()->account(-1));
        assertThrows(IllegalArgumentException.class,()->account(Double.NaN));
        assertThrows(IllegalArgumentException.class,()->Account.register(null,0));
        assertThrows(IllegalArgumentException.class,()->Account.register("A",0));
        AccountService service = new AccountService();
        service.addAccount(a);
        assertThrows(IllegalArgumentException.class,()->service.addAccount(account(10)));
        assertFalse(account(50).transfer(a,10,1000));
    }

    @Test void statesAndOverflows() {
        Account a = account(100);
        for(String state : new String[]{"Suspended","Frozen","Unverified","Closed"}) {
            Account other = new Account("ACC-1002",100,state);
            assertFalse(other.deposit(10));
            assertFalse(other.withdraw(10));
            assertFalse(other.transfer(a,10,1000));
            assertFalse(a.transfer(other,10,1000));
        }
        assertEquals(100,a.getBalance());
        Account full = new Account("ACC-1002",Account.MAX_BALANCE,"Verified");
        assertFalse(a.transfer(full,1,1000));
        assertEquals(100,a.getBalance());
    }

    @Test void sharedLedger() {
        AccountService store = new AccountService();
        store.addAccount(account(2000));
        store.addAccount(new Account("ACC-2001",500,"Verified"));
        ClientController first = new ClientController(store);
        ClientController second = new ClientController(store);
        assertEquals("Transfer successful",first.handleTransfer("ACC-1001","ACC-2001",800));
        assertTrue(second.handleTransfer("ACC-1001","ACC-2001",800).startsWith("Transfer failed"));
        assertEquals(200,second.getRemainingDailyTransferLimit("ACC-1001"));
        assertEquals(1000,second.getRemainingDailyTransferLimit("ACC-2001"));
        assertEquals(1300,store.findAccount("ACC-2001").getBalance());
    }

    @Test void creditAcrossWorkflows() {
        AccountService store = new AccountService();
        Account a = account(2000);
        store.addAccount(a);
        store.addAccount(new Account("ACC-2001",0,"Verified"));
        String denied = "Transaction denied: Credit score below 600 threshold for high-value requests.";
        for(int score : new int[]{599,600}) {
            ClientController c = new ClientController(store,Clock.systemUTC(),id -> score);
            assertEquals(score==599 ? denied : "Loan eligible",c.requestLoan("ACC-1001",500.01));
            assertEquals(score==599 ? denied : "Transfer successful",c.handleTransfer("ACC-1001","ACC-2001",500.01));
            assertEquals(score==599 ? denied : "Withdrawal successful",c.handleWithdrawal("ACC-1001",500.01));
            assertEquals(score==599 ? 0 : 500.01,c.getDailyTransferred("ACC-1001"));
            assertEquals(score==599 ? 2000 : 999.98,a.getBalance());
            assertEquals("Loan request rejected",c.requestLoan("ACC-9999",1));
            assertEquals("Loan request rejected",c.requestLoan("ACC-1001",0));
            assertEquals("Loan request rejected",c.requestLoan("ACC-1001",.001));
        }
        a.updateStatus("Violation");
        assertEquals("Loan request rejected",new ClientController(store).requestLoan("ACC-1001",1));
    }

    @Test void highValueInvalidRequestsHaveNoSideEffects() {
        AccountService store = new AccountService();
        Account a = account(600);
        Account b = new Account("ACC-2001",900,"Suspended");
        store.addAccount(a);
        store.addAccount(b);
        ClientController c = new ClientController(store,Clock.systemUTC(),id -> {
            throw new AssertionError("Invalid request should not reach score provider");
        });
        for (String id : new String[]{"ACC-9999","ACC-2001"})
            assertTrue(c.handleWithdrawal(id,550).startsWith("Withdrawal failed"));
        assertTrue(c.handleWithdrawal("ACC-1001",550.001).startsWith("Withdrawal failed"));
        assertTrue(c.handleTransfer("ACC-1001","ACC-2001",550.001).startsWith("Transfer failed"));
        assertTrue(c.handleTransfer("ACC-1001","ACC-2001",650).startsWith("Transfer failed"));
        assertTrue(c.handleTransfer("ACC-2001","ACC-1001",550).startsWith("Transfer failed"));
        assertEquals(600,a.getBalance());
        assertEquals(900,b.getBalance());
        assertEquals(0,c.getDailyTransferred("ACC-1001"));
    }

    @Test void scoreAndMetricsEdges() {
        CreditScoreService c = new CreditScoreService();
        assertFalse(c.check(700,100,"Unverified"));
        assertFalse(c.check(900,100,"Suspended"));
        assertFalse(c.check(700,Double.NaN,"Verified"));
        assertEquals("",c.denialMessage(500,501,"Closed"));
        assertEquals("",c.denialMessage(500,500,"Verified"));
        assertEquals("",c.denialMessage(299,501,"Verified"));
        assertEquals("",c.denialMessage(600,501,"Verified"));
        assertFalse(TransactionProcessor.validateTransactionMetrics(1,0,"Verified",700));
        assertFalse(TransactionProcessor.validateTransactionMetrics(.001,100,"Verified",700));
        assertFalse(TransactionProcessor.validateTransactionMetrics(1,Double.NaN,"Verified",700));
    }
}
