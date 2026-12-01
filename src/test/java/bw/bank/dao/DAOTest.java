package bw.bank.dao;

import bw.bank.model.*;
import bw.bank.service.AuthenticationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class DAOTest {
    private CustomerDAO customerDAO;
    private AccountDAO accountDAO;
    private StaffDAO staffDAO;
    private TransactionDAO transactionDAO;

    @BeforeEach
    void setUp() throws Exception {
        Files.deleteIfExists(Path.of("test_banking.db"));
        DatabaseConnection.setDbUrl("jdbc:sqlite:test_banking.db");

        customerDAO = new CustomerDAO();
        accountDAO = new AccountDAO();
        staffDAO = new StaffDAO();
        transactionDAO = new TransactionDAO();
    }

    @Test
    void testCustomerDAO() throws Exception {
        String hash = AuthenticationService.hashPassword("pass123");
        EmployedCustomer cust = new EmployedCustomer(
                "CUST-901", "Kabo", "Tau", "112233445",
                "72111222", "Block 8, Gaborone", "kabo.t", hash,
                "Mascom", "CBD, Gaborone"
        );
        customerDAO.save(cust);

        Customer byUsername = customerDAO.findByUsername("kabo.t");
        assertNotNull(byUsername);
        assertEquals("CUST-901", byUsername.getCustomerId());
        assertInstanceOf(EmployedCustomer.class, byUsername);

        Customer byId = customerDAO.findById("CUST-901");
        assertNotNull(byId);
        assertFalse(customerDAO.search("Thabo").isEmpty());
    }

    @Test
    void testAccountDAO() throws Exception {
        Account newAcc = new SavingsAccount("ACC-9001", 1000.00, "Main Mall", LocalDate.now(), "CUST-001");
        accountDAO.save(newAcc);

        Account loaded = accountDAO.findByNumber("ACC-9001");
        assertNotNull(loaded);
        assertEquals(1000.00, loaded.getBalance(), 0.01);

        loaded.deposit(750.00);
        try (Connection conn = DatabaseConnection.getConnection()) {
            accountDAO.updateBalance(loaded, conn);
        }

        Account updated = accountDAO.findByNumber("ACC-9001");
        assertEquals(1750.00, updated.getBalance(), 0.01);
        assertTrue(accountDAO.findByCustomerId("CUST-001").size() >= 3);
    }

    @Test
    void testStaffDAO() throws Exception {
        BankStaff admin = staffDAO.findByUsername("admin");
        assertNotNull(admin);
        assertEquals("STF-001", admin.getStaffId());
    }

    @Test
    void testTransactionDAO() throws Exception {
        Transaction txn = new Transaction(
                "TXN-9001", "ACC-1001", LocalDateTime.now(),
                "DEPOSIT", 600.00, 3100.00, "DAO Unit Test"
        );

        try (Connection conn = DatabaseConnection.getConnection()) {
            transactionDAO.save(txn, conn);
        }

        List<Transaction> history = transactionDAO.findByAccountNumber("ACC-1001");
        assertTrue(history.stream().anyMatch(t -> "TXN-9001".equals(t.getTransactionId())));
    }
}