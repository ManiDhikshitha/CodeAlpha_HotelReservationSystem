import java.io.BufferedReader;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

/**
 * Hotel Reservation System
 * -----------------------
 * A console-based Java program to search, book, and manage hotel rooms.
 * Features:
 *   - Room categorization: Standard, Deluxe, Suite
 *   - Search available rooms (optionally filtered by category)
 *   - Make and cancel reservations
 *   - Simulated payment processing
 *   - View full booking details
 *   - OOP design: Room, Reservation, Hotel, PaymentSimulator classes
 *   - File I/O to persist rooms and reservations (hotel_data.txt)
 */
public class HotelReservationSystem {

    static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // ==================================================================
    //  MODEL: Room category
    // ==================================================================
    enum RoomCategory {
        STANDARD(99.00),
        DELUXE(159.00),
        SUITE(249.00);

        final double basePricePerNight;

        RoomCategory(double basePricePerNight) {
            this.basePricePerNight = basePricePerNight;
        }
    }

    // ==================================================================
    //  MODEL: Room
    // ==================================================================
    static class Room {
        String roomNumber;
        RoomCategory category;
        boolean available;

        Room(String roomNumber, RoomCategory category, boolean available) {
            this.roomNumber = roomNumber;
            this.category = category;
            this.available = available;
        }

        double pricePerNight() {
            return category.basePricePerNight;
        }
    }

    // ==================================================================
    //  MODEL: Reservation
    // ==================================================================
    static class Reservation {
        String reservationId;
        String guestName;
        String roomNumber;
        RoomCategory category;
        LocalDate checkIn;
        LocalDate checkOut;
        double totalCost;
        String paymentStatus; // "PAID" or "PENDING"
        String bookingDate;

        Reservation(String reservationId, String guestName, String roomNumber, RoomCategory category,
                    LocalDate checkIn, LocalDate checkOut, double totalCost, String paymentStatus) {
            this.reservationId = reservationId;
            this.guestName = guestName;
            this.roomNumber = roomNumber;
            this.category = category;
            this.checkIn = checkIn;
            this.checkOut = checkOut;
            this.totalCost = totalCost;
            this.paymentStatus = paymentStatus;
            this.bookingDate = LocalDate.now().format(DATE_FMT);
        }

        long nights() {
            return ChronoUnit.DAYS.between(checkIn, checkOut);
        }

        void printDetails() {
            System.out.println("-------------------------------------------------");
            System.out.println("Reservation ID : " + reservationId);
            System.out.println("Guest Name     : " + guestName);
            System.out.println("Room           : " + roomNumber + " (" + category + ")");
            System.out.println("Check-In       : " + checkIn.format(DATE_FMT));
            System.out.println("Check-Out      : " + checkOut.format(DATE_FMT));
            System.out.println("Nights         : " + nights());
            System.out.printf("Total Cost     : $%.2f%n", totalCost);
            System.out.println("Payment Status : " + paymentStatus);
            System.out.println("Booked On      : " + bookingDate);
            System.out.println("-------------------------------------------------");
        }

        String toFileLine() {
            return reservationId + "|" + guestName + "|" + roomNumber + "|" + category + "|" +
                    checkIn.format(DATE_FMT) + "|" + checkOut.format(DATE_FMT) + "|" +
                    totalCost + "|" + paymentStatus + "|" + bookingDate;
        }

        static Reservation fromFileLine(String line) {
            String[] p = line.split("\\|");
            Reservation r = new Reservation(
                    p[0], p[1], p[2], RoomCategory.valueOf(p[3]),
                    LocalDate.parse(p[4], DATE_FMT), LocalDate.parse(p[5], DATE_FMT),
                    Double.parseDouble(p[6]), p[7]
            );
            r.bookingDate = p[8];
            return r;
        }
    }

    // ==================================================================
    //  SERVICE: Payment simulator
    // ==================================================================
    static class PaymentSimulator {
        static java.util.Random rand = new java.util.Random();

        /** Simulates processing a card payment. ~90% success rate. Returns true if successful. */
        static boolean processPayment(String cardNumber, double amount) {
            System.out.println("\nProcessing payment of $" + String.format("%.2f", amount) + " ...");
            try {
                Thread.sleep(600); // brief simulated delay
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
            }
            boolean success = rand.nextDouble() < 0.9;
            if (success) {
                System.out.println("Payment approved. Thank you!");
            } else {
                System.out.println("Payment declined. Please try a different card.");
            }
            return success;
        }

        static boolean isValidCardFormat(String cardNumber) {
            String digitsOnly = cardNumber.replaceAll("\\s", "");
            return digitsOnly.matches("\\d{16}");
        }
    }

    // ==================================================================
    //  SERVICE: Hotel (core business logic)
    // ==================================================================
    static class Hotel {
        List<Room> rooms = new ArrayList<>();
        List<Reservation> reservations = new ArrayList<>();
        int nextReservationNum = 1;

        void initializeDefaultRooms() {
            String[] standardNums = {"101", "102", "103", "104"};
            String[] deluxeNums = {"201", "202", "203"};
            String[] suiteNums = {"301", "302"};

            for (String num : standardNums) rooms.add(new Room(num, RoomCategory.STANDARD, true));
            for (String num : deluxeNums) rooms.add(new Room(num, RoomCategory.DELUXE, true));
            for (String num : suiteNums) rooms.add(new Room(num, RoomCategory.SUITE, true));
        }

        List<Room> searchAvailableRooms(RoomCategory filterCategory) {
            List<Room> result = new ArrayList<>();
            for (Room r : rooms) {
                if (r.available && (filterCategory == null || r.category == filterCategory)) {
                    result.add(r);
                }
            }
            return result;
        }

        Room findRoom(String roomNumber) {
            for (Room r : rooms) {
                if (r.roomNumber.equalsIgnoreCase(roomNumber)) return r;
            }
            return null;
        }

        Reservation findReservation(String reservationId) {
            for (Reservation res : reservations) {
                if (res.reservationId.equalsIgnoreCase(reservationId)) return res;
            }
            return null;
        }

        String generateReservationId() {
            String id = String.format("RES%04d", nextReservationNum);
            nextReservationNum++;
            return id;
        }

        Reservation bookRoom(String guestName, Room room, LocalDate checkIn, LocalDate checkOut, boolean paid) {
            long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
            double totalCost = nights * room.pricePerNight();

            Reservation reservation = new Reservation(
                    generateReservationId(), guestName, room.roomNumber, room.category,
                    checkIn, checkOut, totalCost, paid ? "PAID" : "PENDING"
            );

            reservations.add(reservation);
            room.available = false;
            return reservation;
        }

        boolean cancelReservation(String reservationId) {
            Reservation res = findReservation(reservationId);
            if (res == null) return false;

            reservations.remove(res);
            Room room = findRoom(res.roomNumber);
            if (room != null) room.available = true;
            return true;
        }
    }

    // ==================================================================
    //  PERSISTENCE: File I/O
    // ==================================================================
    static final String DATA_FILE = "hotel_data.txt";

    static void saveData(Hotel hotel) {
        try (FileWriter fw = new FileWriter(DATA_FILE)) {
            for (Room r : hotel.rooms) {
                fw.write("ROOM," + r.roomNumber + "," + r.category + "," + r.available + "\n");
            }
            for (Reservation res : hotel.reservations) {
                fw.write("RES," + res.toFileLine() + "\n");
            }
            fw.write("NEXTID," + hotel.nextReservationNum + "\n");
            System.out.println("Hotel data saved to " + DATA_FILE);
        } catch (IOException e) {
            System.out.println("Error saving data: " + e.getMessage());
        }
    }

    static Hotel loadData() {
        java.io.File file = new java.io.File(DATA_FILE);
        if (!file.exists()) return null;

        Hotel hotel = new Hotel();
        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] parts = line.split(",", 2);
                switch (parts[0]) {
                    case "ROOM": {
                        String[] rp = parts[1].split(",");
                        Room room = new Room(rp[0], RoomCategory.valueOf(rp[1]), Boolean.parseBoolean(rp[2]));
                        hotel.rooms.add(room);
                        break;
                    }
                    case "RES": {
                        hotel.reservations.add(Reservation.fromFileLine(parts[1]));
                        break;
                    }
                    case "NEXTID": {
                        hotel.nextReservationNum = Integer.parseInt(parts[1]);
                        break;
                    }
                }
            }
            return hotel;
        } catch (IOException e) {
            System.out.println("Error loading data: " + e.getMessage());
            return null;
        }
    }

    // ==================================================================
    //  MAIN PROGRAM / CONTROLLER
    // ==================================================================
    static Scanner scanner = new Scanner(System.in);
    static Hotel hotel;

    public static void main(String[] args) {
        System.out.println("=========================================");
        System.out.println("      HOTEL RESERVATION SYSTEM");
        System.out.println("=========================================");

        initializeHotel();

        boolean running = true;
        while (running) {
            printMenu();
            int choice = readInt("Enter your choice: ");

            switch (choice) {
                case 1:
                    searchRooms();
                    break;
                case 2:
                    bookRoomFlow();
                    break;
                case 3:
                    cancelReservationFlow();
                    break;
                case 4:
                    viewAllBookings();
                    break;
                case 5:
                    viewBookingById();
                    break;
                case 6:
                    saveData(hotel);
                    break;
                case 7:
                    saveData(hotel);
                    running = false;
                    System.out.println("\nData saved. Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice. Please try again.");
            }
        }
        scanner.close();
    }

    static void initializeHotel() {
        Hotel loaded = loadData();
        if (loaded != null) {
            System.out.println("\nExisting hotel data found and loaded (" + loaded.rooms.size() +
                    " rooms, " + loaded.reservations.size() + " reservations).");
            hotel = loaded;
        } else {
            hotel = new Hotel();
            hotel.initializeDefaultRooms();
            System.out.println("\nNo saved data found. Initialized a fresh hotel with default rooms.");
        }
    }

    static void printMenu() {
        System.out.println("\n----------------- MENU -----------------");
        System.out.println("1. Search Available Rooms");
        System.out.println("2. Book a Room");
        System.out.println("3. Cancel a Reservation");
        System.out.println("4. View All Bookings");
        System.out.println("5. View Booking by Reservation ID");
        System.out.println("6. Save Data");
        System.out.println("7. Save & Exit");
        System.out.println("------------------------------------------");
    }

    static void searchRooms() {
        System.out.println("\nFilter by category?");
        System.out.println("1. All");
        System.out.println("2. Standard");
        System.out.println("3. Deluxe");
        System.out.println("4. Suite");
        int choice = readInt("Enter choice: ");

        RoomCategory filter = null;
        switch (choice) {
            case 2: filter = RoomCategory.STANDARD; break;
            case 3: filter = RoomCategory.DELUXE; break;
            case 4: filter = RoomCategory.SUITE; break;
            default: filter = null;
        }

        List<Room> available = hotel.searchAvailableRooms(filter);
        if (available.isEmpty()) {
            System.out.println("\nNo available rooms match your filter.");
            return;
        }

        System.out.println("\n================ AVAILABLE ROOMS ================");
        System.out.printf("%-10s %-12s %-15s%n", "Room #", "Category", "Price/Night");
        System.out.println("--------------------------------------------------");
        for (Room r : available) {
            System.out.printf("%-10s %-12s $%-14.2f%n", r.roomNumber, r.category, r.pricePerNight());
        }
        System.out.println("==================================================");
    }

    static void bookRoomFlow() {
        searchRooms();

        System.out.print("\nEnter room number to book (or 0 to cancel): ");
        String roomNumber = scanner.nextLine().trim();
        if (roomNumber.equals("0")) return;

        Room room = hotel.findRoom(roomNumber);
        if (room == null) {
            System.out.println("Room not found.");
            return;
        }
        if (!room.available) {
            System.out.println("That room is not currently available.");
            return;
        }

        System.out.print("Enter guest name: ");
        String guestName = scanner.nextLine().trim();
        if (guestName.isEmpty()) guestName = "Guest";

        LocalDate checkIn = readDate("Enter check-in date (yyyy-MM-dd): ");
        LocalDate checkOut = readDate("Enter check-out date (yyyy-MM-dd): ");

        if (!checkOut.isAfter(checkIn)) {
            System.out.println("Check-out date must be after check-in date. Booking cancelled.");
            return;
        }

        long nights = ChronoUnit.DAYS.between(checkIn, checkOut);
        double totalCost = nights * room.pricePerNight();
        System.out.printf("%nRoom %s (%s) x %d night(s) = $%.2f total%n",
                room.roomNumber, room.category, nights, totalCost);

        System.out.print("Proceed to payment? (y/n): ");
        String proceed = scanner.nextLine().trim().toLowerCase();
        if (!proceed.equals("y")) {
            System.out.println("Booking cancelled.");
            return;
        }

        System.out.print("Enter 16-digit card number (simulation only, no real payment): ");
        String card = scanner.nextLine().trim();

        boolean paid;
        if (!PaymentSimulator.isValidCardFormat(card)) {
            System.out.println("Invalid card format. Proceeding with reservation marked as PENDING payment.");
            paid = false;
        } else {
            paid = PaymentSimulator.processPayment(card, totalCost);
        }

        Reservation reservation = hotel.bookRoom(guestName, room, checkIn, checkOut, paid);
        System.out.println("\nBooking confirmed!");
        reservation.printDetails();
    }

    static void cancelReservationFlow() {
        if (hotel.reservations.isEmpty()) {
            System.out.println("\nThere are no reservations to cancel.");
            return;
        }
        System.out.print("\nEnter reservation ID to cancel: ");
        String id = scanner.nextLine().trim();

        boolean success = hotel.cancelReservation(id);
        if (success) {
            System.out.println("Reservation " + id + " cancelled successfully. Room is now available again.");
        } else {
            System.out.println("Reservation ID not found.");
        }
    }

    static void viewAllBookings() {
        if (hotel.reservations.isEmpty()) {
            System.out.println("\nNo bookings yet.");
            return;
        }
        System.out.println("\n================ ALL BOOKINGS ================");
        for (Reservation res : hotel.reservations) {
            res.printDetails();
        }
    }

    static void viewBookingById() {
        if (hotel.reservations.isEmpty()) {
            System.out.println("\nNo bookings yet.");
            return;
        }
        System.out.print("\nEnter reservation ID: ");
        String id = scanner.nextLine().trim();
        Reservation res = hotel.findReservation(id);

        if (res == null) {
            System.out.println("Reservation not found.");
            return;
        }
        res.printDetails();
    }

    static int readInt(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return Integer.parseInt(scanner.nextLine().trim());
            } catch (NumberFormatException e) {
                System.out.println("Invalid input. Please enter a whole number.");
            }
        }
    }

    static LocalDate readDate(String prompt) {
        while (true) {
            try {
                System.out.print(prompt);
                return LocalDate.parse(scanner.nextLine().trim(), DATE_FMT);
            } catch (Exception e) {
                System.out.println("Invalid date format. Please use yyyy-MM-dd (e.g., 2026-08-15).");
            }
        }
    }
}
