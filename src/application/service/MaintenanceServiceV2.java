package application.service;

import infrastructure.persistence.interfaces.ATMRepository;

import java.util.Map;

/**
 * Version 2 Maintenance Service - FULL MAINTENANCE ACCESS.
 * This is an EXTENSION of Version 1, not a modification.
 *
 * Open/Closed Principle:
 * - MaintenanceServiceV1 remains UNCHANGED (closed for modification)
 * - MaintenanceServiceV2 EXTENDS functionality (open for extension)
 *
 * New capabilities in V2:
 * - Replenish cash
 * - Refill ink
 * - Restock paper
 * - Update software
 *
 * Bank Actor: NOT involved (all operations are local to ATM)
 */
public class MaintenanceServiceV2 extends MaintenanceService {

    /**
     * Constructor with dependency injection.
     */
    public MaintenanceServiceV2(ATMRepository atmRepository) {
        super(atmRepository);
    }

    /**
     * Version 2: Maintenance operations are ALLOWED.
     * Returns true to enable full technician access.
     */
    @Override
    public boolean isMaintenanceAllowed() {
        return true;  // Full access in Version 2
    }

    /**
     * Replenishes ATM cash by denomination.
     * Version 2: Fully functional.
     */
    @Override
    public void replenishCash(Map<Integer, Integer> denominations) {
        // Add cash to ATM for each denomination
        for (Map.Entry<Integer, Integer> entry : denominations.entrySet()) {
            int denomination = entry.getKey();
            int count = entry.getValue();

            if (count > 0) {
                atm.addCash(denomination, count);
            }
        }

        // Save ATM state to persistence
        atmRepository.save(atm);
    }

    /**
     * Refills ink to 100%.
     * Version 2: Fully functional.
     */
    @Override
    public void refillInk() {
        atm.refillInk();
        atmRepository.save(atm);
    }

    /**
     * Restocks paper by adding sheets.
     * Version 2: Fully functional.
     */
    @Override
    public void restockPaper(int sheets) {
        if (sheets > 0) {
            atm.restockPaper(sheets);
            atmRepository.save(atm);
        }
    }

    /**
     * Updates software version.
     * Version 2: Fully functional.
     */
    @Override
    public void updateSoftware(String newVersion) {
        atm.setSoftwareVersion(newVersion);
        atmRepository.save(atm);
    }
}