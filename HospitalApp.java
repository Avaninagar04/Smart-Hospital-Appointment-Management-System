import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import java.util.stream.Collectors;

public class HospitalApp {

    // ===================== Records / Models =====================
    record Doctor(int id, String name, String specialization, int fee) {}
    record Patient(int id, String name) {}

    enum Status { BOOKED, CANCELLED }

    record Appointment(int id, int patientId, String patientName, int doctorId, String doctorName,
                       LocalDate date, LocalTime time, int fee, Status status) {
        Appointment withStatus(Status s) {
            return new Appointment(id, patientId, patientName, doctorId, doctorName, date, time, fee, s);
        }
    }

    // Sealed interface for booking outcome
    sealed interface BookingResult permits Booked, Rejected {}
    record Booked(Appointment appointment) implements BookingResult {}
    record Rejected(String reason) implements BookingResult {}

    // ===================== Predefined Data =====================
    static final List<Doctor> DOCTORS = List.of(
            new Doctor(101, "Dr. Amit", "Cardiologist", 800),
            new Doctor(102, "Dr. Priya", "Dermatologist", 600),
            new Doctor(103, "Dr. Rahul", "Neurologist", 1000),
            new Doctor(104, "Dr. Neha", "Dentist", 500),
            new Doctor(105, "Dr. Karan", "Orthopedic", 700));

    static final Map<Integer, Doctor> DOCTOR_MAP = Map.of(
            101, DOCTORS.get(0), 102, DOCTORS.get(1), 103, DOCTORS.get(2),
            104, DOCTORS.get(3), 105, DOCTORS.get(4));

    static final List<Patient> PATIENTS = List.of(
            new Patient(201, "Rahul"), new Patient(202, "Anita"), new Patient(203, "Suresh"),
            new Patient(204, "Meera"), new Patient(205, "Vikram"));

    static final Map<Integer, Patient> PATIENT_MAP = Map.of(
            201, PATIENTS.get(0), 202, PATIENTS.get(1), 203, PATIENTS.get(2),
            204, PATIENTS.get(3), 205, PATIENTS.get(4));

    // ===================== State =====================
    static final Map<Integer, Appointment> appointments = new LinkedHashMap<>();
    static int nextAppointmentId = 5001;

    // ===================== Functional interfaces =====================
    static final Predicate<Doctor> FEE_ABOVE_600 = d -> d.fee() > 600;
    static final Function<Doctor, String> DOCTOR_FORMAT =
            d -> String.format("%-5d %-12s %-15s Rs.%d", d.id(), d.name(), d.specialization(), d.fee());
    static final Consumer<Doctor> DOCTOR_PRINTER = d -> System.out.println(DOCTOR_FORMAT.apply(d));
    static final Supplier<LocalDate> TODAY = LocalDate::now;

    static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH);

    // ===================== Lookups (Optional) =====================
    static Optional<Doctor> findDoctor(int id) { return Optional.ofNullable(DOCTOR_MAP.get(id)); }
    static Optional<Patient> findPatient(int id) { return Optional.ofNullable(PATIENT_MAP.get(id)); }
    static Optional<Appointment> findAppointment(int id) { return Optional.ofNullable(appointments.get(id)); }

    // ===================== Module 1 =====================
    static void displayDoctors() {
        System.out.println("\n========== ALL DOCTORS ==========");
        DOCTORS.forEach(DOCTOR_PRINTER);

        System.out.println("\n--- Doctors with fee above Rs.600 ---");
        DOCTORS.stream().filter(FEE_ABOVE_600).forEach(DOCTOR_PRINTER);

        System.out.println("\n--- Doctors sorted by fee ---");
        DOCTORS.stream().sorted(Comparator.comparingInt(Doctor::fee)).forEach(DOCTOR_PRINTER);
    }

    static void searchDoctorBySpecialization(String spec) {
        List<Doctor> result = DOCTORS.stream()
                .filter(d -> d.specialization().toLowerCase().contains(spec.toLowerCase()))
                .toList();
        System.out.println("\n========== SEARCH RESULT ==========");
        if (result.isEmpty()) System.out.println("No doctors found for: " + spec);
        else result.forEach(DOCTOR_PRINTER);
    }

    static void searchPatient(int id) {
        System.out.println("\n========== PATIENT DETAILS ==========");
        findPatient(id).ifPresentOrElse(
                p -> System.out.println("Patient ID: " + p.id() + " | Name: " + p.name()),
                () -> System.out.println("No patient found with ID: " + id));
    }

    // ===================== Module 2 =====================
    static BookingResult book(int patientId, int doctorId, LocalDate date, LocalTime time) {
        Optional<Patient> patient = findPatient(patientId);
        if (patient.isEmpty()) return new Rejected("Invalid Patient ID: " + patientId);
        Optional<Doctor> doctor = findDoctor(doctorId);
        if (doctor.isEmpty()) return new Rejected("Invalid Doctor ID: " + doctorId);

        boolean clash = appointments.values().stream().anyMatch(a ->
                a.doctorId() == doctorId && a.date().equals(date) && a.time().equals(time)
                        && a.status() == Status.BOOKED);
        if (clash) return new Rejected("Doctor already has a booking on " + date.format(DATE_FMT)
                + " at " + time.format(TIME_FMT));

        Doctor d = doctor.get();
        Patient p = patient.get();
        Appointment a = new Appointment(nextAppointmentId++, p.id(), p.name(), d.id(), d.name(),
                date, time, d.fee(), Status.BOOKED);
        appointments.put(a.id(), a);
        return new Booked(a);
    }

    static void printAppointment(Appointment a) {
        System.out.printf("ID: %d | Patient: %s | Doctor: %s | Date: %s | Time: %s | Fee: Rs.%d | %s%n",
                a.id(), a.patientName(), a.doctorName(), a.date().format(DATE_FMT),
                a.time().format(TIME_FMT), a.fee(), a.status());
    }

    static void bookAppointment(Scanner sc) {
        System.out.println("\n========== BOOK APPOINTMENT ==========");
        try {
            int pid = Integer.parseInt(prompt(sc, "Enter Patient ID: "));
            int did = Integer.parseInt(prompt(sc, "Enter Doctor ID: "));
            LocalDate date = LocalDate.parse(prompt(sc, "Enter Date (yyyy-MM-dd): "));
            LocalTime time = LocalTime.parse(prompt(sc, "Enter Time (HH:mm): "));

            BookingResult result = book(pid, did, date, time);
            if (result instanceof Booked b) {
                Appointment a = b.appointment();
                System.out.println("\n========== CONFIRMATION ==========");
                System.out.println("Appointment ID  : " + a.id());
                System.out.println("Patient Name    : " + a.patientName());
                System.out.println("Doctor Name     : " + a.doctorName());
                System.out.println("Appointment     : " + a.date().format(DATE_FMT));
                System.out.println("Time            : " + a.time().format(TIME_FMT));
                System.out.println("Consultation Fee: Rs." + a.fee());
                System.out.println("Status          : " + a.status());
                System.out.println("Appointment booked successfully!");
            } else if (result instanceof Rejected r) {
                System.out.println("Booking failed: " + r.reason());
            }
        } catch (NumberFormatException e) {
            System.out.println("Invalid number entered.");
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date/time format. Use yyyy-MM-dd and HH:mm.");
        }
    }

    static void displayAppointments() {
        System.out.println("\n========== ALL APPOINTMENTS ==========");
        if (appointments.isEmpty()) System.out.println("No appointments found.");
        else appointments.values().forEach(HospitalApp::printAppointment);
    }

    static void searchAppointment(int id) {
        System.out.println("\n========== APPOINTMENT DETAILS ==========");
        findAppointment(id).ifPresentOrElse(HospitalApp::printAppointment,
                () -> System.out.println("No appointment found with ID: " + id));
    }

    static void cancelAppointment(int id) {
        Optional<Appointment> found = findAppointment(id);
        if (found.isEmpty()) {
            System.out.println("No appointment found with ID: " + id);
            return;
        }
        Appointment a = found.get();
        String message = switch (a.status()) {
            case CANCELLED -> "Appointment " + id + " is already cancelled.";
            case BOOKED -> {
                appointments.put(id, a.withStatus(Status.CANCELLED));
                yield "Appointment " + id + " cancelled successfully.";
            }
        };
        System.out.println(message);
    }

    static void displayTodaysAppointments() {
        System.out.println("\n========== TODAY'S APPOINTMENTS ==========");
        LocalDate today = TODAY.get();
        List<Appointment> list = appointments.values().stream()
                .filter(a -> a.date().equals(today)).toList();
        if (list.isEmpty()) System.out.println("No appointments scheduled for today.");
        else list.forEach(HospitalApp::printAppointment);
    }

    // ===================== Module 3 =====================
    static long countByStatus(List<Appointment> list, Status s) {
        return list.stream().filter(a -> a.status() == s).count();
    }

    static int totalRevenue(List<Appointment> list) {
        return list.stream().filter(a -> a.status() == Status.BOOKED).mapToInt(Appointment::fee).sum();
    }

    static Map<String, Long> doctorWiseCounts(List<Appointment> list) {
        return list.stream().collect(
                Collectors.groupingBy(Appointment::doctorName, LinkedHashMap::new, Collectors.counting()));
    }

    static String topDoctor(Map<String, Long> counts) {
        return counts.entrySet().stream().max(Map.Entry.comparingByValue())
                .map(e -> e.getKey() + " (" + e.getValue() + ")").orElse("N/A");
    }

    static void hospitalReport() {
        var list = List.copyOf(appointments.values());
        var counts = doctorWiseCounts(list);
        System.out.println("\n========== HOSPITAL REPORT ==========");
        System.out.println("Total Appointments  : " + list.size());
        System.out.println("Booked Appointments : " + countByStatus(list, Status.BOOKED));
        System.out.println("Cancelled           : " + countByStatus(list, Status.CANCELLED));
        System.out.println("Total Revenue       : Rs." + totalRevenue(list));
        System.out.println("Busiest Doctor      : " + topDoctor(counts));
        System.out.println("\nDoctor Wise Appointments:");
        counts.forEach((doc, n) -> System.out.println(doc + " : " + n));
        System.out.println("\nReport Generated Successfully!");
    }

    static void asyncReport() {
        var snapshot = List.copyOf(appointments.values());
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            // Task 1: appointment statistics (Callable + Future)
            Callable<String> statsTask = () -> {
                TimeUnit.MILLISECONDS.sleep(500);
                var counts = doctorWiseCounts(snapshot);
                String perDoctor = counts.entrySet().stream()
                        .map(e -> e.getKey() + " : " + e.getValue())
                        .collect(Collectors.joining("\n"));
                return """
                        Total Appointments  : %d
                        Booked Appointments : %d
                        Cancelled           : %d
                        Busiest Doctor      : %s
                        Doctor Wise Appointments:
                        %s""".formatted(snapshot.size(), countByStatus(snapshot, Status.BOOKED),
                        countByStatus(snapshot, Status.CANCELLED), topDoctor(counts), perDoctor);
            };
            Future<String> statsFuture = executor.submit(statsTask);

            // Task 2: total revenue (CompletableFuture)
            CompletableFuture<Integer> revenueFuture = CompletableFuture.supplyAsync(() -> {
                try { TimeUnit.MILLISECONDS.sleep(500); } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                return totalRevenue(snapshot);
            }, executor);

            System.out.println("\nGenerating report asynchronously...");
            revenueFuture
                    .thenApply(revenue -> {
                        try {
                            return """
                                    ========== ASYNC HOSPITAL REPORT ==========
                                    %s
                                    Total Revenue       : Rs.%d
                                    Async Report Generated Successfully!""".formatted(statsFuture.get(), revenue);
                        } catch (InterruptedException | ExecutionException e) {
                            throw new CompletionException(e);
                        }
                    })
                    .thenAccept(System.out::println)
                    .join();
        } finally {
            executor.shutdown();
        }
    }

    // ===================== Console =====================
    static String prompt(Scanner sc, String msg) {
        String line;
        do {
            System.out.print(msg);
            line = sc.nextLine().strip();
        } while (line.isBlank() && !msg.isEmpty());
        return line;
    }

    static int readInt(Scanner sc, String msg) {
        try { return Integer.parseInt(prompt(sc, msg)); }
        catch (NumberFormatException e) { return -1; }
    }

    static void printMenu() {
        System.out.println("""

                =====================================
                HOSPITAL APPOINTMENT MANAGEMENT
                =====================================
                1. Display All Doctors
                2. Search Doctor By Specialization
                3. Search Patient By ID
                4. Book Appointment
                5. Display All Appointments
                6. Search Appointment By ID
                7. Cancel Appointment
                8. Display Today's Appointments
                9. Generate Hospital Report
                10. Generate Async Report
                11. Exit""");
    }

    public static void main(String[] args) {
        try (Scanner sc = new Scanner(System.in)) {
            boolean running = true;
            while (running) {
                printMenu();
                int choice = readInt(sc, "Enter Your Choice: ");
                switch (choice) {
                    case 1 -> displayDoctors();
                    case 2 -> searchDoctorBySpecialization(prompt(sc, "Enter Specialization: "));
                    case 3 -> searchPatient(readInt(sc, "Enter Patient ID: "));
                    case 4 -> bookAppointment(sc);
                    case 5 -> displayAppointments();
                    case 6 -> searchAppointment(readInt(sc, "Enter Appointment ID: "));
                    case 7 -> cancelAppointment(readInt(sc, "Enter Appointment ID: "));
                    case 8 -> displayTodaysAppointments();
                    case 9 -> hospitalReport();
                    case 10 -> asyncReport();
                    case 11 -> { System.out.println("Thank you. Goodbye!"); running = false; }
                    default -> System.out.println("Invalid choice. Try again.");
                }
            }
        }
    }
}