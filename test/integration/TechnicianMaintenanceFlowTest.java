package integration;

import application.service.*;
import domain.core.*;
import infrastructure.factory.UserFactory;
import infrastructure.persistence.interfaces.*;
import infrastructure.persistence.json.*;
import org.junit.jupiter.api.*;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration test for complete technician maintenance workflow in Version 2.
 * Tests interaction between authentication, maintenance services, and persistence.
 *
 * This verifies the EXTENDED functionality in V2
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class TechnicianMaintenanceFlowTest {

    private static final String TEST_DATA_DIR = "test-data-v2/";

    private AuthenticationService authService;
    private MaintenanceServiceV2 maintenanceService;
    private UserRepository userRepository;
    private ATMRepository atmRepository;
    private Technician testTechnician;

    @BeforeAll
    void setUpAll() {
        // Create test data directory
        new File(TEST_DATA_DIR).mkdirs();
    }

    @BeforeEach
    void setUp() {
        // Reset ATM singleton for clean test
        ATM.resetInstance();

        // Initialize repositories with test directory
        userRepository = new JsonUserRepository(TEST_DATA_DIR);
        atmRepository = new JsonATMRepository(TEST_DATA_DIR);

        // Initialize services
        authService = new AuthenticationService(userRepository);
        maintenanceService = new MaintenanceServiceV2(atmRepository);

        // Create test technician
        testTechnician = (Technician) UserFactory.createUser(
                "TECH001", "TestTech", "9999", Role.TECHNICIAN
        );
        userRepository.save(testTechnician);

        // Save initial ATM state
        atmRepository.save(ATM.getInstance());
    }

    @AfterEach
    void tearDown() {
        // Clean up test data files
        try {
            Files.deleteIfExists(Paths.get(TEST_DATA_DIR + "users.json"));
            Files.deleteIfExists(Paths.get(TEST_DATA_DIR + "atm.json"));
        } catch (Exception e) {
            // Ignore cleanup errors
        }
    }

    @AfterAll
    void tearDownAll() {
        // Remove test data directory
        new File(TEST_DATA_DIR).delete();
    }

    @Test
    @DisplayName("Complete maintenance flow: authenticate technician and perform all operations")
    void testCompleteTechnicianMaintenanceFlow() {
        // Step 1: Authenticate technician
        User authenticatedUser = authService.authenticate("TestTech", "9999");
        assertNotNull(authenticatedUser);
        assertEquals(Role.TECHNICIAN, authenticatedUser.getRole());
        assertTrue(authenticatedUser instanceof Technician);

        // Step 2: Verify maintenance is allowed in V2
        assertTrue(maintenanceService.isMaintenanceAllowed());

        // Step 3: Get initial ATM state
        ATM atm = ATM.getInstance();
        double initialCash = atm.getTotalCash();
        int initialInk = atm.getInkLevel();
        int initialPaper = atm.getPaperLevel();
        String initialVersion = atm.getSoftwareVersion();

        // Step 4: Replenish cash
        Map<Integer, Integer> cashToAdd = new HashMap<>();
        cashToAdd.put(100, 10); // 10x€100 = €1000
        cashToAdd.put(50, 20);  // 20x€50 = €1000
        maintenanceService.replenishCash(cashToAdd);

        // Step 5: Refill ink
        maintenanceService.refillInk();

        // Step 6: Restock paper
        maintenanceService.restockPaper(100);

        // Step 7: Update software
        maintenanceService.updateSoftware("2.0");

        // Step 8: Verify all changes
        assertEquals(initialCash + 2000, atm.getTotalCash());
        assertEquals(100, atm.getInkLevel());
        assertEquals(initialPaper + 100, atm.getPaperLevel());
        assertEquals("2.0", atm.getSoftwareVersion());

        // Step 9: Verify persistence - reload from file
        ATM.resetInstance();
        ATM reloadedATM = atmRepository.load();

        assertEquals(initialCash + 2000, reloadedATM.getTotalCash());
        assertEquals(100, reloadedATM.getInkLevel());
        assertEquals(initialPaper + 100, reloadedATM.getPaperLevel());
        assertEquals("2.0", reloadedATM.getSoftwareVersion());
    }

    @Test
    @DisplayName("Technician should be able to perform multiple cash replenishments")
    void testMultipleCashReplenishments() {
        ATM atm = ATM.getInstance();
        double initialCash = atm.getTotalCash();

        // First replenishment
        Map<Integer, Integer> firstBatch = new HashMap<>();
        firstBatch.put(100, 5);
        maintenanceService.replenishCash(firstBatch);

        // Second replenishment
        Map<Integer, Integer> secondBatch = new HashMap<>();
        secondBatch.put(50, 10);
        maintenanceService.replenishCash(secondBatch);

        // Third replenishment
        Map<Integer, Integer> thirdBatch = new HashMap<>();
        thirdBatch.put(20, 25);
        maintenanceService.replenishCash(thirdBatch);

        // Verify total
        double expectedTotal = initialCash + (5*100) + (10*50) + (25*20);
        assertEquals(expectedTotal, atm.getTotalCash());
    }

    @Test
    @DisplayName("ATM status should reflect all maintenance changes")
    void testATMStatusAfterMaintenance() {
        ATM atm = ATM.getInstance();

        // Perform maintenance
        Map<Integer, Integer> cash = new HashMap<>();
        cash.put(100, 5);
        maintenanceService.replenishCash(cash);
        maintenanceService.refillInk();
        maintenanceService.restockPaper(50);
        maintenanceService.updateSoftware("2.1");

        // Get status report
        String status = maintenanceService.getATMStatus();

        // Verify status contains updated values
        assertTrue(status.contains("100%")); // Ink refilled
        assertTrue(status.contains("2.1"));  // Software updated
        assertTrue(status.contains(String.format("%.2f", atm.getTotalCash()))); // Cash updated
    }

    @Test
    @DisplayName("V2: Ink can be refilled multiple times")
    void testMultipleInkRefills() {
        ATM atm = ATM.getInstance();

        // Use some ink
        atm.setInkLevel(30);

        // Refill
        maintenanceService.refillInk();
        assertEquals(100, atm.getInkLevel());

        // Use more ink
        atm.setInkLevel(10);

        // Refill again
        maintenanceService.refillInk();
        assertEquals(100, atm.getInkLevel());
    }

    @Test
    @DisplayName("V2: Software version can be updated incrementally")
    void testIncrementalSoftwareUpdates() {
        ATM atm = ATM.getInstance();

        maintenanceService.updateSoftware("2.0");
        assertEquals("2.0", atm.getSoftwareVersion());

        maintenanceService.updateSoftware("2.1");
        assertEquals("2.1", atm.getSoftwareVersion());

        maintenanceService.updateSoftware("3.0");
        assertEquals("3.0", atm.getSoftwareVersion());
    }
}