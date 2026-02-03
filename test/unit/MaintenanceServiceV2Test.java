package unit;

import application.service.MaintenanceServiceV2;
import domain.core.ATM;
import infrastructure.persistence.interfaces.ATMRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit test for MaintenanceServiceV2.
 * Tests Version 2 maintenance operations in isolation using a mock repository.
 *
 * This demonstrates the EXTENSION of V1 functionality (Open/Closed Principle).
 */
class MaintenanceServiceV2Test {

    private MaintenanceServiceV2 maintenanceService;
    private MockATMRepository mockRepository;
    private ATM atm;

    @BeforeEach
    void setUp() {
        // Reset ATM singleton for clean test
        ATM.resetInstance();

        // Create mock repository
        mockRepository = new MockATMRepository();

        // Create service with mock repository
        maintenanceService = new MaintenanceServiceV2(mockRepository);

        // Get ATM instance
        atm = ATM.getInstance();
    }

    @Test
    @DisplayName("V2: Maintenance operations should be allowed")
    void testMaintenanceAllowed() {
        // V2 allows maintenance
        assertTrue(maintenanceService.isMaintenanceAllowed());
    }

    @Test
    @DisplayName("V2: Should replenish cash successfully")
    void testReplenishCash() {
        // Arrange
        double initialCash = atm.getTotalCash();
        Map<Integer, Integer> denominations = new HashMap<>();
        denominations.put(100, 5);  // Add 5x€100
        denominations.put(50, 10);  // Add 10x€50

        // Act
        maintenanceService.replenishCash(denominations);

        // Assert
        double expectedIncrease = (5 * 100) + (10 * 50); // €500 + €500 = €1000
        assertEquals(initialCash + expectedIncrease, atm.getTotalCash());
        assertTrue(mockRepository.wasSaveCalled());
    }

    @Test
    @DisplayName("V2: Should refill ink to 100%")
    void testRefillInk() {
        // Arrange
        atm.setInkLevel(5);  // Set to low ink

        // Act
        maintenanceService.refillInk();

        // Assert
        assertEquals(100, atm.getInkLevel());
        assertTrue(mockRepository.wasSaveCalled());
    }

    @Test
    @DisplayName("V2: Should restock paper successfully")
    void testRestockPaper() {
        // Arrange
        int initialPaper = atm.getPaperLevel();
        int sheetsToAdd = 50;

        // Act
        maintenanceService.restockPaper(sheetsToAdd);

        // Assert
        assertEquals(initialPaper + sheetsToAdd, atm.getPaperLevel());
        assertTrue(mockRepository.wasSaveCalled());
    }

    @Test
    @DisplayName("V2: Should not restock paper with zero or negative sheets")
    void testRestockPaperInvalid() {
        // Arrange
        int initialPaper = atm.getPaperLevel();

        // Act
        maintenanceService.restockPaper(0);
        maintenanceService.restockPaper(-5);

        // Assert
        assertEquals(initialPaper, atm.getPaperLevel()); // Unchanged
    }

    @Test
    @DisplayName("V2: Should update software version")
    void testUpdateSoftware() {
        // Arrange
        String newVersion = "2.5";

        // Act
        maintenanceService.updateSoftware(newVersion);

        // Assert
        assertEquals(newVersion, atm.getSoftwareVersion());
        assertTrue(mockRepository.wasSaveCalled());
    }

    @Test
    @DisplayName("V2: Should persist ATM state after each operation")
    void testPersistenceAfterOperations() {
        // Test that save is called after each operation

        mockRepository.resetSaveFlag();
        maintenanceService.refillInk();
        assertTrue(mockRepository.wasSaveCalled());

        mockRepository.resetSaveFlag();
        maintenanceService.restockPaper(10);
        assertTrue(mockRepository.wasSaveCalled());

        mockRepository.resetSaveFlag();
        maintenanceService.updateSoftware("3.0");
        assertTrue(mockRepository.wasSaveCalled());
    }

    /**
     * Mock implementation of ATMRepository for testing.
     * Tracks whether save() was called without actual file I/O.
     */
    private static class MockATMRepository implements ATMRepository {
        private boolean saveCalled = false;

        @Override
        public ATM load() {
            return ATM.getInstance();
        }

        @Override
        public void save(ATM atm) {
            saveCalled = true;
        }

        public boolean wasSaveCalled() {
            return saveCalled;
        }

        public void resetSaveFlag() {
            saveCalled = false;
        }
    }
}