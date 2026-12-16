import java.util.*;

/**
 * Railway Reservation System
 * DSA Project using Graph, Queue, Hashing and Sorting (Java, JDK 8+)
 *
 * Submitted by : Richa Soni (RU-25-11157), Project No. 66
 * Session      : 2026-27
 *
 * Data structures used:
 *   - Graph    : Map<String, List<String>> adjacency list of stations (BFS route search)
 *   - Queue    : Queue<Booking> per train (FIFO waiting list)
 *   - Hashing  : HashMap<String, Booking> for fast booking-ID lookup
 *   - Sorting  : Collections.sort with a Comparator to sort trains by fare
 *
 * Note: All train data below is illustrative sample data, not live railway information.
 */

// ------------------------------------------------------------------
// Train
// ------------------------------------------------------------------
class Train {
    private final String trainNo;
    private final String name;
    private final String source;
    private final String destination;
    private final int fare;
    private final int totalSeats;
    private int availableSeats;
    private final List<String> stops;

    Train(String trainNo, String name, int fare, int totalSeats, String... stops) {
        this.trainNo = trainNo;
        this.name = name;
        this.stops = new ArrayList<String>(Arrays.asList(stops));
        this.source = this.stops.get(0);
        this.destination = this.stops.get(this.stops.size() - 1);
        this.fare = fare;
        this.totalSeats = totalSeats;
        this.availableSeats = totalSeats;
    }

    String getTrainNo()       { return trainNo; }
    String getName()          { return name; }
    String getSource()        { return source; }
    String getDestination()   { return destination; }
    int getFare()             { return fare; }
    int getTotalSeats()       { return totalSeats; }
    int getAvailableSeats()   { return availableSeats; }
    List<String> getStops()   { return stops; }

    boolean checkAvailability() { return availableSeats > 0; }

    void bookSeat()    { if (availableSeats > 0) availableSeats--; }
    void releaseSeat() { if (availableSeats < totalSeats) availableSeats++; }

    String getDetails() {
        return String.format("%-7s %-22s %-12s -> %-12s Fare: Rs.%-5d Seats: %d/%d",
                trainNo, name, source, destination, fare, availableSeats, totalSeats);
    }
}

// ------------------------------------------------------------------
// Booking
// ------------------------------------------------------------------
class Booking {
    static final String CONFIRMED = "CONFIRMED";
    static final String WAITING   = "WAITING";
    static final String CANCELLED = "CANCELLED";

    private final String bookingId;
    private final String passengerName;
    private final String trainNo;
    private String status;

    Booking(String bookingId, String passengerName, String trainNo, String status) {
        this.bookingId = bookingId;
        this.passengerName = passengerName;
        this.trainNo = trainNo;
        this.status = status;
    }

    String getBookingId()     { return bookingId; }
    String getPassengerName() { return passengerName; }
    String getTrainNo()       { return trainNo; }
    String getStatus()        { return status; }
    void updateStatus(String status) { this.status = status; }

    String getDetails() {
        return "Booking ID: " + bookingId + ", Passenger: " + passengerName
                + ", Train: " + trainNo + ", Status: " + status;
    }
}

// ------------------------------------------------------------------
// RailwayNetwork (Graph - adjacency list, BFS route search)
// ------------------------------------------------------------------
class RailwayNetwork {
    private final Map<String, List<String>> graph = new TreeMap<String, List<String>>();
    private final Map<String, String> canonicalNames = new HashMap<String, String>(); // lower-case -> display name

    void addStation(String name) {
        if (!graph.containsKey(name)) {
            graph.put(name, new ArrayList<String>());
            canonicalNames.put(name.toLowerCase(), name);
        }
    }

    /** Adds a two-way direct connection between two stations. */
    void addConnection(String from, String to) {
        addStation(from);
        addStation(to);
        if (!graph.get(from).contains(to)) graph.get(from).add(to);
        if (!graph.get(to).contains(from)) graph.get(to).add(from);
    }

    /** Returns the station's proper name (case-insensitive lookup) or null. */
    String findStation(String input) {
        return canonicalNames.get(input.trim().toLowerCase());
    }

    /** BFS: returns the path with the fewest stops, or an empty list if not connected. */
    List<String> findRouteBFS(String start, String end) {
        List<String> path = new ArrayList<String>();
        if (!graph.containsKey(start) || !graph.containsKey(end)) return path;

        Queue<String> queue = new LinkedList<String>();
        Map<String, String> parent = new HashMap<String, String>();
        Set<String> visited = new HashSet<String>();

        queue.add(start);
        visited.add(start);
        parent.put(start, null);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (current.equals(end)) break;
            for (String next : graph.get(current)) {
                if (!visited.contains(next)) {
                    visited.add(next);
                    parent.put(next, current);
                    queue.add(next);
                }
            }
        }

        if (!visited.contains(end)) return path;

        for (String at = end; at != null; at = parent.get(at)) {
            path.add(0, at);
        }
        return path;
    }

    void displayNetwork() {
        System.out.println("Station connections:");
        for (Map.Entry<String, List<String>> e : graph.entrySet()) {
            System.out.println("  " + e.getKey() + " -> " + e.getValue());
        }
    }
}

// ------------------------------------------------------------------
// TrainSorter (Sorting by fare)
// ------------------------------------------------------------------
class TrainSorter {
    static List<Train> sortByFare(List<Train> trains) {
        List<Train> sorted = new ArrayList<Train>(trains);
        Collections.sort(sorted, new Comparator<Train>() {
            public int compare(Train a, Train b) {
                return Integer.compare(a.getFare(), b.getFare());
            }
        });
        return sorted;
    }

    static void displaySortedTrains(List<Train> trains) {
        List<Train> sorted = sortByFare(trains);
        for (Train t : sorted) {
            System.out.println(t.getDetails());
        }
    }
}

// ------------------------------------------------------------------
// Main application (menu-driven UserInterface)
// ------------------------------------------------------------------
public class Railway_Reservation_System {

    private static final List<Train> trains = new ArrayList<Train>();
    private static final Map<String, Train> trainMap = new HashMap<String, Train>();
    private static final RailwayNetwork network = new RailwayNetwork();

    // Hashing: bookingId -> Booking
    private static final Map<String, Booking> bookings = new HashMap<String, Booking>();
    // Queue: waiting list for each train (FIFO)
    private static final Map<String, Queue<Booking>> waitingLists = new HashMap<String, Queue<Booking>>();

    private static int bookingCounter = 1000;
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        loadSampleData();

        int choice;
        do {
            showMainMenu();
            choice = readInt("Enter choice: ");
            switch (choice) {
                case 1: displayTrains(); break;
                case 2: searchRoute();   break;
                case 3: bookTicket();    break;
                case 4: cancelTicket();  break;
                case 5: searchBooking(); break;
                case 6: System.out.println("Thank you for using the Railway Reservation System. Goodbye!"); break;
                default: System.out.println("Invalid choice. Please enter a number from 1 to 6.");
            }
        } while (choice != 6);

        scanner.close();
    }

    // ---------------- Setup ----------------

    private static void loadSampleData() {
        addTrain(new Train("12801", "Purushottam Express", 1450, 3,
                "Puri", "Bhubaneswar", "Bilaspur", "Raipur", "Durg", "Nagpur", "Bhopal", "New Delhi"));
        addTrain(new Train("12833", "Howrah Mumbai Mail", 1150, 2,
                "Howrah", "Tatanagar", "Bilaspur", "Raipur", "Durg", "Nagpur", "Mumbai"));
        addTrain(new Train("12410", "Gondwana Express", 950, 3,
                "Raipur", "Durg", "Nagpur", "Bhopal", "New Delhi"));
        addTrain(new Train("18237", "Chhattisgarh Express", 600, 2,
                "Bilaspur", "Raipur", "Durg"));
        addTrain(new Train("12129", "Azad Hind Express", 1300, 4,
                "Pune", "Mumbai", "Nagpur", "Durg", "Raipur", "Howrah"));
    }

    private static void addTrain(Train t) {
        trains.add(t);
        trainMap.put(t.getTrainNo(), t);
        waitingLists.put(t.getTrainNo(), new LinkedList<Booking>());

        // Build the station graph from consecutive stops of the train route
        List<String> stops = t.getStops();
        for (int i = 0; i < stops.size() - 1; i++) {
            network.addConnection(stops.get(i), stops.get(i + 1));
        }
    }

    // ---------------- Menu ----------------

    private static void showMainMenu() {
        System.out.println();
        System.out.println("--- RAILWAY RESERVATION SYSTEM ---");
        System.out.println("1. View trains sorted by fare");
        System.out.println("2. Search route between stations");
        System.out.println("3. Book ticket");
        System.out.println("4. Cancel booking");
        System.out.println("5. Check booking");
        System.out.println("6. Exit");
    }

    // ---------------- Operations ----------------

    /** 1. View trains sorted by fare. */
    private static void displayTrains() {
        System.out.println();
        System.out.println("Trains sorted by fare (low to high):");
        System.out.println("---------------------------------------------------------------------------------");
        TrainSorter.displaySortedTrains(trains);
        System.out.println("---------------------------------------------------------------------------------");
    }

    /** 2. Search route between two stations using BFS on the station graph. */
    private static void searchRoute() {
        network.displayNetwork();
        String fromInput = readLine("Enter source station: ");
        String toInput = readLine("Enter destination station: ");

        String from = network.findStation(fromInput);
        String to = network.findStation(toInput);

        if (from == null || to == null) {
            System.out.println("One or both stations were not found in the network.");
            return;
        }
        if (from.equals(to)) {
            System.out.println("Source and destination are the same station.");
            return;
        }

        List<String> route = network.findRouteBFS(from, to);
        if (route.isEmpty()) {
            System.out.println("No route found between " + from + " and " + to + ".");
            return;
        }

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < route.size(); i++) {
            sb.append(route.get(i));
            if (i < route.size() - 1) sb.append(" -> ");
        }
        System.out.println("Route found (" + (route.size() - 1) + " hop(s)): " + sb);

        // Show trains that directly cover both stations in the right order
        boolean anyDirect = false;
        for (Train t : trains) {
            int i = t.getStops().indexOf(from);
            int j = t.getStops().indexOf(to);
            if (i != -1 && j != -1) {
                if (!anyDirect) {
                    System.out.println("Trains running through both stations:");
                    anyDirect = true;
                }
                System.out.println("  " + t.getTrainNo() + " - " + t.getName());
            }
        }
        if (!anyDirect) {
            System.out.println("No single train covers this route; change of trains is required.");
        }
    }

    /** 3. Book ticket: confirm if a seat is free, otherwise add to the waiting queue. */
    private static void bookTicket() {
        String name = readLine("Passenger name: ");
        if (name.isEmpty()) {
            System.out.println("Passenger name cannot be empty.");
            return;
        }

        String trainNo = readLine("Train number: ");
        Train train = trainMap.get(trainNo);
        if (train == null) {
            System.out.println("Invalid train number.");
            return;
        }

        String id = "RB" + (++bookingCounter);
        Booking booking;

        if (train.checkAvailability()) {
            train.bookSeat();
            booking = new Booking(id, name, trainNo, Booking.CONFIRMED);
        } else {
            booking = new Booking(id, name, trainNo, Booking.WAITING);
            waitingLists.get(trainNo).add(booking); // enqueue (FIFO)
        }

        bookings.put(id, booking); // hashing
        System.out.println("Booking created: " + booking.getDetails());
        if (Booking.WAITING.equals(booking.getStatus())) {
            System.out.println("No seats available. You are at waiting position "
                    + waitingLists.get(trainNo).size() + ".");
        }
    }

    /** 4. Cancel booking by ID; promote the first waiting passenger if possible. */
    private static void cancelTicket() {
        String id = readLine("Enter booking ID: ").toUpperCase();
        Booking booking = bookings.get(id);

        if (booking == null) {
            System.out.println("Booking ID not found.");
            return;
        }
        if (Booking.CANCELLED.equals(booking.getStatus())) {
            System.out.println("This booking is already cancelled.");
            return;
        }

        Train train = trainMap.get(booking.getTrainNo());
        Queue<Booking> waiting = waitingLists.get(booking.getTrainNo());

        if (Booking.CONFIRMED.equals(booking.getStatus())) {
            booking.updateStatus(Booking.CANCELLED);
            train.releaseSeat();
            System.out.println("Booking cancelled: " + booking.getDetails());

            // Promote the first waiting passenger (skip any already-cancelled entries)
            while (!waiting.isEmpty() && train.checkAvailability()) {
                Booking next = waiting.poll(); // dequeue (FIFO)
                if (Booking.WAITING.equals(next.getStatus())) {
                    train.bookSeat();
                    next.updateStatus(Booking.CONFIRMED);
                    System.out.println("Waiting passenger promoted: " + next.getDetails());
                }
            }
        } else { // WAITING
            waiting.remove(booking);
            booking.updateStatus(Booking.CANCELLED);
            System.out.println("Waiting-list booking cancelled: " + booking.getDetails());
        }
    }

    /** 5. Check booking using HashMap lookup. */
    private static void searchBooking() {
        String id = readLine("Enter booking ID: ").toUpperCase();
        Booking booking = bookings.get(id);
        if (booking == null) {
            System.out.println("Booking ID not found.");
        } else {
            System.out.println(booking.getDetails());
        }
    }

    // ---------------- Input helpers (basic validation) ----------------

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return scanner.hasNextLine() ? scanner.nextLine().trim() : "";
    }

    private static int readInt(String prompt) {
        String line = readLine(prompt);
        try {
            return Integer.parseInt(line);
        } catch (NumberFormatException e) {
            return -1; // treated as an invalid menu choice
        }
    }
}
