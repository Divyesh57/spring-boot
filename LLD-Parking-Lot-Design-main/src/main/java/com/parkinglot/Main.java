package com.parkinglot;

import com.parkinglot.config.PricingConfig;
import com.parkinglot.enums.PaymentMethod;
import com.parkinglot.enums.SpotType;
import com.parkinglot.enums.VehicleType;
import com.parkinglot.exception.ParkingLotException;
import com.parkinglot.model.FloorOccupancy;
import com.parkinglot.model.ParkingLot;
import com.parkinglot.model.ParkingTicket;
import com.parkinglot.model.PaymentReceipt;
import com.parkinglot.service.ParkingManager;
import com.parkinglot.service.SimulatedPaymentService;
import com.parkinglot.strategy.BestFitSpotStrategy;
import com.parkinglot.strategy.HourlyParkingFeeCalculator;
import com.parkinglot.strategy.NearestAvailableSpotStrategy;
import com.parkinglot.strategy.ParkingAllocationStrategy;

import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Scanner;

/**
 * Console-based entry point for the Parking Lot Management System.
 * Responsible solely for user interaction; delegates all business logic to ParkingManager.
 */
public class Main {
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    private final Scanner scanner;
    private ParkingManager parkingManager;
    private SimulatedPaymentService paymentService;

    public Main(Scanner scanner) {
        this.scanner = scanner;
    }

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            new Main(scanner).run();
        }
    }

    public void run() {
        System.out.println("=========================================");
        System.out.println("   PARKING LOT MANAGEMENT SYSTEM (LLD)   ");
        System.out.println("=========================================");

        initializeParkingLotMenu();

        boolean running = true;
        while (running) {
            printMainMenu();
            int choice = readInt("Select an option: ");
            switch (choice) {
                case 1 -> handleAddFloor();
                case 2 -> handleAddSpots();
                case 3 -> handleVehicleEntry();
                case 4 -> handleVehicleExit();
                case 5 -> handleViewAvailability();
                case 6 -> handleViewOccupancy();
                case 7 -> handleSwitchStrategy();
                case 8 -> handleTogglePaymentFailure();
                case 9 -> initializeParkingLotMenu();
                case 0 -> {
                    System.out.println("Exiting Parking Lot Management System. Goodbye!");
                    running = false;
                }
                default -> System.out.println("Invalid option. Please choose between 0 and 9.");
            }
        }
    }

    private void initializeParkingLotMenu() {
        System.out.println("\n--- Initialize Parking Lot ---");
        String lotName = readNonBlankString("Enter parking lot name [default: Central Plaza Parking]: ",
                "Central Plaza Parking");

        ParkingAllocationStrategy strategy = chooseAllocationStrategy();
        PricingConfig pricingConfig = PricingConfig.fromDefaultResource();
        this.paymentService = new SimulatedPaymentService();
        ParkingLot parkingLot = new ParkingLot(lotName, strategy);
        this.parkingManager = new ParkingManager(
                parkingLot,
                new HourlyParkingFeeCalculator(pricingConfig),
                paymentService
        );

        int floorCount = readPositiveInt("Enter initial number of floors to configure: ");
        for (int floor = 1; floor <= floorCount; floor++) {
            parkingManager.addFloor(floor);
            System.out.println("Configuring Floor " + floor + ":");
            int motoSpots = readNonNegativeInt("  Number of MOTORCYCLE spots: ");
            int compactSpots = readNonNegativeInt("  Number of COMPACT spots: ");
            int largeSpots = readNonNegativeInt("  Number of LARGE spots: ");

            registerSpotsOnFloor(floor, SpotType.MOTORCYCLE, "M", motoSpots);
            registerSpotsOnFloor(floor, SpotType.COMPACT, "C", compactSpots);
            registerSpotsOnFloor(floor, SpotType.LARGE, "L", largeSpots);
        }

        System.out.println("\nInitialized '" + lotName + "' with "
                + parkingManager.getParkingLot().getFloorCount() + " floor(s) and "
                + parkingManager.getParkingLot().getTotalCapacity() + " total spots.");
        printPricingRates(pricingConfig);
    }

    private void printPricingRates(PricingConfig config) {
        System.out.println("Configured Hourly Rates:");
        for (VehicleType type : VehicleType.values()) {
            System.out.println("  - " + type + ": Rs. " + config.getHourlyRate(type) + "/hr (partial hours rounded up)");
        }
    }

    private void printMainMenu() {
        System.out.println("\n================ MAIN MENU ================");
        System.out.println("Lot: " + parkingManager.getParkingLot().getName()
                + " | Strategy: " + parkingManager.getAllocationStrategy().getStrategyName());
        System.out.println("1. Register New Floor");
        System.out.println("2. Register Parking Spots to Floor");
        System.out.println("3. Vehicle Entry (Issue Ticket)");
        System.out.println("4. Vehicle Exit (Calculate Fee & Pay)");
        System.out.println("5. View Available Parking Spots");
        System.out.println("6. View Parking Lot Occupancy & Active Vehicles");
        System.out.println("7. Switch Allocation Strategy");
        System.out.println("8. Toggle Simulated Payment Failure");
        System.out.println("9. Re-initialize New Parking Lot");
        System.out.println("0. Exit");
        System.out.println("===========================================");
    }

    private void handleAddFloor() {
        int floorNumber = readPositiveInt("Enter new floor number: ");
        try {
            parkingManager.addFloor(floorNumber);
            System.out.println("Floor " + floorNumber + " registered successfully.");
        } catch (IllegalArgumentException | ParkingLotException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private void handleAddSpots() {
        int floorNumber = readPositiveInt("Enter target floor number: ");
        SpotType spotType = chooseSpotType();
        int count = readPositiveInt("Enter number of " + spotType + " spots to add: ");
        String prefix = switch (spotType) {
            case MOTORCYCLE -> "M";
            case COMPACT -> "C";
            case LARGE -> "L";
        };
        try {
            int added = registerSpotsOnFloor(floorNumber, spotType, prefix, count);
            System.out.println("Added " + added + " " + spotType + " spot(s) to Floor " + floorNumber + ".");
        } catch (IllegalArgumentException | ParkingLotException e) {
            System.out.println("Error: " + e.getMessage());
        }
    }

    private int registerSpotsOnFloor(int floorNumber, SpotType spotType, String prefix, int count) {
        int existingCount = parkingManager.getOccupancyByFloor().stream()
                .filter(f -> f.getFloorNumber() == floorNumber)
                .findFirst()
                .map(f -> f.getTotalSpots(spotType))
                .orElse(0);

        for (int i = 1; i <= count; i++) {
            String spotId = "F" + floorNumber + "-" + prefix + (existingCount + i);
            parkingManager.addSpot(floorNumber, spotId, spotType);
        }
        return count;
    }

    private void handleVehicleEntry() {
        VehicleType vehicleType = chooseVehicleType();
        String licensePlate = readNonBlankString("Enter vehicle license plate: ", null);
        try {
            ParkingTicket ticket = parkingManager.enterVehicle(vehicleType, licensePlate);
            System.out.println("\n--- PARKING TICKET ISSUED ---");
            System.out.println("Ticket ID    : " + ticket.getTicketId());
            System.out.println("Vehicle      : " + ticket.getVehicle());
            System.out.println("Assigned Spot: " + ticket.getParkingSpot().getSpotId()
                    + " (Floor " + ticket.getParkingSpot().getFloorNumber()
                    + ", " + ticket.getParkingSpot().getSpotType() + ")");
            System.out.println("Entry Time   : " + TIME_FORMATTER.format(ticket.getEntryTime()));
            System.out.println("-----------------------------");
        } catch (ParkingLotException e) {
            System.out.println("Entry Rejected: " + e.getMessage());
        }
    }

    private void handleVehicleExit() {
        String ticketId = readNonBlankString("Enter parking ticket ID (e.g., TKT-0001): ", null);
        try {
            BigDecimal estimatedFee = parkingManager.calculateCurrentFee(ticketId);
            System.out.println("Calculated Parking Fee: Rs. " + estimatedFee);

            PaymentMethod method = choosePaymentMethod();
            PaymentReceipt receipt = parkingManager.exitVehicle(ticketId, method);

            System.out.println("\n--- PAYMENT RECEIPT ---");
            System.out.println("Receipt ID    : " + receipt.receiptId());
            System.out.println("Ticket ID     : " + receipt.ticketId());
            System.out.println("Vehicle       : " + receipt.vehicleType() + " [" + receipt.licensePlate() + "]");
            System.out.println("Released Spot : " + receipt.spotId() + " (Floor " + receipt.floorNumber() + ")");
            System.out.println("Entry Time    : " + TIME_FORMATTER.format(receipt.entryTime()));
            System.out.println("Exit Time     : " + TIME_FORMATTER.format(receipt.exitTime()));
            System.out.println("Billed Hours  : " + receipt.billedHours() + " hr(s)");
            System.out.println("Amount Paid   : Rs. " + receipt.amountPaid() + " via " + receipt.paymentMethod());
            System.out.println("Status        : " + receipt.paymentStatus());
            System.out.println("-----------------------");
        } catch (ParkingLotException e) {
            System.out.println("Exit Failed: " + e.getMessage());
        }
    }

    private void handleViewAvailability() {
        List<FloorOccupancy> floors = parkingManager.getOccupancyByFloor();
        System.out.println("\n--- PARKING AVAILABILITY ---");
        if (floors.isEmpty()) {
            System.out.println("No floors registered.");
            return;
        }
        for (FloorOccupancy floor : floors) {
            System.out.printf("Floor %d -> Total Free: %d/%d | MOTORCYCLE: %d | COMPACT: %d | LARGE: %d%n",
                    floor.getFloorNumber(),
                    floor.getAvailableSpots(),
                    floor.getTotalSpots(),
                    floor.getAvailableSpots(SpotType.MOTORCYCLE),
                    floor.getAvailableSpots(SpotType.COMPACT),
                    floor.getAvailableSpots(SpotType.LARGE));
        }
    }

    private void handleViewOccupancy() {
        ParkingLot lot = parkingManager.getParkingLot();
        System.out.println("\n--- PARKING LOT OCCUPANCY ---");
        System.out.println("Total Capacity  : " + lot.getTotalCapacity());
        System.out.println("Occupied Spots  : " + lot.getTotalOccupiedSpots());
        System.out.println("Available Spots : " + lot.getTotalAvailableSpots());

        for (FloorOccupancy floor : parkingManager.getOccupancyByFloor()) {
            System.out.printf("  Floor %d: %d occupied / %d total%n",
                    floor.getFloorNumber(), floor.getOccupiedSpots(), floor.getTotalSpots());
        }

        List<ParkingTicket> activeTickets = parkingManager.getActiveTickets();
        System.out.println("\nActive Tickets (" + activeTickets.size() + "):");
        if (activeTickets.isEmpty()) {
            System.out.println("  None");
        } else {
            for (ParkingTicket ticket : activeTickets) {
                System.out.printf("  %s | %s | Spot: %s (F%d) | Entered: %s%n",
                        ticket.getTicketId(),
                        ticket.getVehicle(),
                        ticket.getParkingSpot().getSpotId(),
                        ticket.getParkingSpot().getFloorNumber(),
                        TIME_FORMATTER.format(ticket.getEntryTime()));
            }
        }
    }

    private void handleSwitchStrategy() {
        ParkingAllocationStrategy strategy = chooseAllocationStrategy();
        parkingManager.setAllocationStrategy(strategy);
        System.out.println("Allocation strategy switched to: " + strategy.getStrategyName());
    }

    private void handleTogglePaymentFailure() {
        System.out.println("1. Normal mode (payments succeed)");
        System.out.println("2. Failure mode (simulate gateway decline)");
        int option = readInt("Select payment simulation mode: ");
        if (option == 1) {
            paymentService.setSimulateFailure(false);
            System.out.println("Payment gateway set to NORMAL mode.");
        } else if (option == 2) {
            paymentService.setSimulateFailure(true);
            System.out.println("Payment gateway set to FAILURE simulation mode.");
        } else {
            System.out.println("Invalid option.");
        }
    }

    private ParkingAllocationStrategy chooseAllocationStrategy() {
        while (true) {
            System.out.println("Select Allocation Strategy:");
            System.out.println("  1. Nearest Available Spot");
            System.out.println("  2. Best-Fit Spot (preserves larger spots)");
            int choice = readInt("Choice [1-2]: ");
            if (choice == 1) {
                return new NearestAvailableSpotStrategy();
            } else if (choice == 2) {
                return new BestFitSpotStrategy();
            }
            System.out.println("Please enter 1 or 2.");
        }
    }

    private VehicleType chooseVehicleType() {
        while (true) {
            System.out.println("Select Vehicle Type: 1. MOTORCYCLE  2. CAR  3. TRUCK");
            int choice = readInt("Choice [1-3]: ");
            switch (choice) {
                case 1 -> { return VehicleType.MOTORCYCLE; }
                case 2 -> { return VehicleType.CAR; }
                case 3 -> { return VehicleType.TRUCK; }
                default -> System.out.println("Please enter 1, 2, or 3.");
            }
        }
    }

    private SpotType chooseSpotType() {
        while (true) {
            System.out.println("Select Spot Type: 1. MOTORCYCLE  2. COMPACT  3. LARGE");
            int choice = readInt("Choice [1-3]: ");
            switch (choice) {
                case 1 -> { return SpotType.MOTORCYCLE; }
                case 2 -> { return SpotType.COMPACT; }
                case 3 -> { return SpotType.LARGE; }
                default -> System.out.println("Please enter 1, 2, or 3.");
            }
        }
    }

    private PaymentMethod choosePaymentMethod() {
        while (true) {
            System.out.println("Select Payment Method: 1. CASH  2. CARD  3. UPI");
            int choice = readInt("Choice [1-3]: ");
            switch (choice) {
                case 1 -> { return PaymentMethod.CASH; }
                case 2 -> { return PaymentMethod.CARD; }
                case 3 -> { return PaymentMethod.UPI; }
                default -> System.out.println("Please enter 1, 2, or 3.");
            }
        }
    }

    private int readInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            String line = scanner.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Invalid integer input. Please try again.");
            }
        }
    }

    private int readPositiveInt(String prompt) {
        while (true) {
            int val = readInt(prompt);
            if (val > 0) {
                return val;
            }
            System.out.println("Value must be greater than 0.");
        }
    }

    private int readNonNegativeInt(String prompt) {
        while (true) {
            int val = readInt(prompt);
            if (val >= 0) {
                return val;
            }
            System.out.println("Value must be 0 or greater.");
        }
    }

    private String readNonBlankString(String prompt, String defaultValue) {
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (!input.isBlank()) {
                return input;
            }
            if (defaultValue != null) {
                return defaultValue;
            }
            System.out.println("Input must not be blank.");
        }
    }
}
