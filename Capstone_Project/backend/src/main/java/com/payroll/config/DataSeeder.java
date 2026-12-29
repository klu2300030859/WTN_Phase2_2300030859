package com.payroll.config;

import com.payroll.entity.*;
import com.payroll.repository.*;
import com.payroll.service.PayrollService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;
    private final EmployeeRepository employeeRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final SalaryStructureRepository salaryRepository;
    private final PayrollRunRepository payrollRunRepository;
    private final PayrollService payrollService;
    private final PasswordEncoder passwordEncoder;
    private final boolean seedEnabled;
    private final String adminPassword;
    private final String hrPassword;
    private final String employeePassword;

    public DataSeeder(
            UserRepository userRepository,
            DepartmentRepository departmentRepository,
            DesignationRepository designationRepository,
            EmployeeRepository employeeRepository,
            AttendanceRepository attendanceRepository,
            LeaveTypeRepository leaveTypeRepository,
            LeaveBalanceRepository leaveBalanceRepository,
            LeaveRequestRepository leaveRequestRepository,
            SalaryStructureRepository salaryRepository,
            PayrollRunRepository payrollRunRepository,
            PayrollService payrollService,
            PasswordEncoder passwordEncoder,
            @Value("${app.seed.enabled:true}") boolean seedEnabled,
            @Value("${app.seed.admin-password:}") String adminPassword,
            @Value("${app.seed.hr-password:}") String hrPassword,
            @Value("${app.seed.employee-password:}") String employeePassword) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.designationRepository = designationRepository;
        this.employeeRepository = employeeRepository;
        this.attendanceRepository = attendanceRepository;
        this.leaveTypeRepository = leaveTypeRepository;
        this.leaveBalanceRepository = leaveBalanceRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.salaryRepository = salaryRepository;
        this.payrollRunRepository = payrollRunRepository;
        this.payrollService = payrollService;
        this.passwordEncoder = passwordEncoder;
        this.seedEnabled = seedEnabled;
        this.adminPassword = adminPassword;
        this.hrPassword = hrPassword;
        this.employeePassword = employeePassword;
    }

    @Override
    public void run(String... args) {
        if (!seedEnabled) {
            return;
        }
        seedUser("admin", "admin@payroll-demo.local", adminPassword, Role.ADMIN, "SEED_ADMIN_PASSWORD");
        seedUser("hr.manager", "priya.nair@payroll-demo.local", hrPassword, Role.HR, "SEED_HR_PASSWORD");
        seedUser("employee", "aarav.sharma@payroll-demo.local", employeePassword, Role.EMPLOYEE, "SEED_EMPLOYEE_PASSWORD");
        seedEmployees();
        seedAttendance();
        seedLeaves();
        seedSalariesAndSamplePayroll();
    }

    private void seedUser(String username, String email, String rawPassword, Role role, String envName) {
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            return;
        }
        if (rawPassword == null || rawPassword.isBlank()) {
            log.warn("Skipping seed for demo user '{}' because {} is not set.", username, envName);
            return;
        }
        User user = new User(username, email, passwordEncoder.encode(rawPassword), role);
        userRepository.save(user);
        log.info("Seeded demo user '{}' with role {}.", username, role);
    }

    private void seedEmployees() {
        if (employeeRepository.count() > 0) {
            return;
        }
        Map<String, Department> deptByCode = departmentRepository.findAll().stream()
                .collect(Collectors.toMap(Department::getCode, d -> d));
        if (deptByCode.size() < 4) {
            return;
        }
        Map<String, Designation> desigByKey = designationRepository.findAll().stream()
                .collect(Collectors.toMap(d -> d.getDepartment().getCode() + ":" + d.getTitle(), d -> d));

        User hrUser = userRepository.findByUsername("hr.manager").orElse(null);
        User empUser = userRepository.findByUsername("employee").orElse(null);

        List<Employee> employees = List.of(
                buildEmp("EMP001", "Aarav", "Sharma", "aarav.sharma@payroll-demo.local", "9876543210",
                        LocalDate.of(1996, 4, 14), LocalDate.of(2022, 6, 1), Gender.MALE, "Bengaluru, KA",
                        deptByCode.get("ENG"), desigByKey.get("ENG:Senior Software Engineer"), "HDFC Bank", "4821", "ABCDE****A", empUser),
                buildEmp("EMP002", "Priya", "Nair", "priya.nair@payroll-demo.local", "9876543211",
                        LocalDate.of(1990, 9, 22), LocalDate.of(2020, 3, 15), Gender.FEMALE, "Kochi, KL",
                        deptByCode.get("HR"), desigByKey.get("HR:HR Manager"), "ICICI Bank", "1934", "FGHIJ****B", hrUser),
                buildEmp("EMP003", "Rohan", "Kulkarni", "rohan.kulkarni@payroll-demo.local", "9876543212",
                        LocalDate.of(1998, 1, 9), LocalDate.of(2023, 8, 1), Gender.MALE, "Pune, MH",
                        deptByCode.get("ENG"), desigByKey.get("ENG:Software Engineer"), "SBI", "7712", "KLMNO****C", null),
                buildEmp("EMP004", "Ananya", "Reddy", "ananya.reddy@payroll-demo.local", "9876543213",
                        LocalDate.of(1992, 11, 3), LocalDate.of(2019, 10, 10), Gender.FEMALE, "Hyderabad, TS",
                        deptByCode.get("ENG"), desigByKey.get("ENG:Tech Lead"), "Axis Bank", "3305", "PQRST****D", null),
                buildEmp("EMP005", "Vikram", "Menon", "vikram.menon@payroll-demo.local", "9876543214",
                        LocalDate.of(1995, 7, 19), LocalDate.of(2021, 5, 17), Gender.MALE, "Chennai, TN",
                        deptByCode.get("FIN"), desigByKey.get("FIN:Senior Accountant"), "Kotak Bank", "6409", "UVWXY****E", null),
                buildEmp("EMP006", "Sneha", "Patel", "sneha.patel@payroll-demo.local", "9876543215",
                        LocalDate.of(1997, 2, 27), LocalDate.of(2023, 1, 9), Gender.FEMALE, "Ahmedabad, GJ",
                        deptByCode.get("FIN"), desigByKey.get("FIN:Accountant"), "HDFC Bank", "8840", "ZABCD****F", null),
                buildEmp("EMP007", "Karthik", "Iyer", "karthik.iyer@payroll-demo.local", "9876543216",
                        LocalDate.of(1999, 6, 11), LocalDate.of(2024, 2, 5), Gender.MALE, "Coimbatore, TN",
                        deptByCode.get("OPS"), desigByKey.get("OPS:Support Associate"), "SBI", "5190", "EFGHI****G", null),
                buildEmp("EMP008", "Meera", "Joshi", "meera.joshi@payroll-demo.local", "9876543217",
                        LocalDate.of(1996, 12, 5), LocalDate.of(2022, 9, 12), Gender.FEMALE, "Jaipur, RJ",
                        deptByCode.get("HR"), desigByKey.get("HR:HR Executive"), "ICICI Bank", "2058", "JKLMN****H", null),
                buildEmp("EMP009", "Arjun", "Verma", "arjun.verma@payroll-demo.local", "9876543218",
                        LocalDate.of(1998, 8, 30), LocalDate.of(2023, 4, 3), Gender.MALE, "Noida, UP",
                        deptByCode.get("OPS"), desigByKey.get("OPS:Operations Executive"), "Axis Bank", "9371", "OPQRS****I", null),
                buildEmp("EMP010", "Divya", "Krishnan", "divya.krishnan@payroll-demo.local", "9876543219",
                        LocalDate.of(1994, 3, 18), LocalDate.of(2021, 11, 1), Gender.FEMALE, "Bengaluru, KA",
                        deptByCode.get("ENG"), desigByKey.get("ENG:Software Engineer"), "HDFC Bank", "1462", "TUVWX****J", null),
                buildEmp("EMP011", "Siddharth", "Rao", "siddharth.rao@payroll-demo.local", "9876543220",
                        LocalDate.of(1999, 10, 8), LocalDate.of(2024, 6, 10), Gender.MALE, "Mysuru, KA",
                        deptByCode.get("OPS"), desigByKey.get("OPS:Support Associate"), "Canara Bank", "6027", "YZABC****K", null),
                buildEmp("EMP012", "Neha", "Kapoor", "neha.kapoor@payroll-demo.local", "9876543221",
                        LocalDate.of(1993, 5, 25), LocalDate.of(2020, 7, 20), Gender.FEMALE, "Gurugram, HR",
                        deptByCode.get("FIN"), desigByKey.get("FIN:Accountant"), "ICICI Bank", "7283", "DEFGH****L", null)
        );
        employeeRepository.saveAll(employees);
        log.info("Seeded {} sample employees.", employees.size());
    }

    private void seedAttendance() {
        if (attendanceRepository.count() > 0) {
            return;
        }
        List<Employee> employees = employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE);
        if (employees.isEmpty()) {
            return;
        }
        User hrUser = userRepository.findByUsername("hr.manager").orElse(null);
        YearMonth prevMonth = YearMonth.now().minusMonths(1);
        List<Attendance> records = new ArrayList<>();

        for (int day = 1; day <= prevMonth.lengthOfMonth(); day++) {
            LocalDate date = prevMonth.atDay(day);
            DayOfWeek dow = date.getDayOfWeek();
            if (dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY) {
                continue;
            }
            for (int i = 0; i < employees.size(); i++) {
                Employee emp = employees.get(i);
                Attendance a = new Attendance();
                a.setEmployee(emp);
                a.setAttendanceDate(date);
                a.setMarkedBy(hrUser);
                // Deterministic realistic pattern
                if ((day + i) % 19 == 0) {
                    a.setStatus(AttendanceStatus.LEAVE);
                    a.setRemarks("Planned leave");
                } else if ((day + i) % 17 == 0) {
                    a.setStatus(AttendanceStatus.HALF_DAY);
                    a.setCheckIn(LocalTime.of(9, 30));
                    a.setCheckOut(LocalTime.of(13, 30));
                    a.setRemarks("Half day");
                } else if (i == 6 && day == 12) {
                    a.setStatus(AttendanceStatus.ABSENT);
                    a.setRemarks("Unplanned absence");
                } else {
                    a.setStatus(AttendanceStatus.PRESENT);
                    a.setCheckIn(LocalTime.of(9, 25));
                    a.setCheckOut(LocalTime.of(18, 25));
                }
                records.add(a);
            }
        }
        attendanceRepository.saveAll(records);
        log.info("Seeded {} attendance records for {}.", records.size(), prevMonth);
    }

    private void seedLeaves() {
        if (leaveRequestRepository.count() > 0) {
            return;
        }
        List<Employee> employees = employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE);
        List<LeaveType> types = leaveTypeRepository.findByActiveTrueOrderByCodeAsc();
        if (employees.size() < 7 || types.isEmpty()) {
            return;
        }
        Map<String, LeaveType> typeByCode = types.stream().collect(Collectors.toMap(LeaveType::getCode, t -> t));
        LeaveType cl = typeByCode.get("CL");
        LeaveType sl = typeByCode.get("SL");
        LeaveType lop = typeByCode.get("LOP");
        if (cl == null || sl == null || lop == null) {
            return;
        }

        int currentYear = LocalDate.now().getYear();
        YearMonth prevMonth = YearMonth.now().minusMonths(1);
        User hrUser = userRepository.findByUsername("hr.manager").orElse(null);

        for (Employee emp : employees) {
            for (LeaveType lt : types) {
                leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(emp.getId(), lt.getId(), currentYear)
                        .orElseGet(() -> leaveBalanceRepository.save(new LeaveBalance(emp, lt, currentYear, lt.getDefaultAnnualQuota())));
            }
        }

        // Approved LOP leave in previous month for EMP007 (demonstrates Loss of Pay in payroll)
        Employee emp7 = employees.get(6);
        saveLeave(emp7, lop, prevMonth.atDay(12), prevMonth.atDay(13), new BigDecimal("2.0"),
                "Personal emergency (unpaid)", LeaveStatus.APPROVED, hrUser, "Approved as LOP");
        updateUsedBalance(emp7, lop, prevMonth.getYear(), new BigDecimal("2.0"));

        // Approved CL for EMP001
        Employee emp1 = employees.get(0);
        saveLeave(emp1, cl, prevMonth.atDay(18), prevMonth.atDay(19), new BigDecimal("2.0"),
                "Family function", LeaveStatus.APPROVED, hrUser, "Enjoy your time off");
        updateUsedBalance(emp1, cl, prevMonth.getYear(), new BigDecimal("2.0"));

        // Pending leaves for dashboard
        LocalDate nextWeek = LocalDate.now().plusDays(4);
        saveLeave(employees.get(2), sl, nextWeek, nextWeek, new BigDecimal("1.0"),
                "Medical checkup", LeaveStatus.PENDING, null, null);
        saveLeave(employees.get(4), cl, nextWeek.plusDays(2), nextWeek.plusDays(3), new BigDecimal("2.0"),
                "Short hometown trip", LeaveStatus.PENDING, null, null);

        // Rejected leave sample
        saveLeave(employees.get(8), cl, prevMonth.atDay(22), prevMonth.atDay(24), new BigDecimal("3.0"),
                "Travel plan", LeaveStatus.REJECTED, hrUser, "Release deadline overlap");

        log.info("Seeded sample leave balances and leave requests.");
    }

    private void saveLeave(Employee emp, LeaveType type, LocalDate start, LocalDate end,
                           BigDecimal days, String reason, LeaveStatus status, User reviewer, String comment) {
        LeaveRequest lr = new LeaveRequest();
        lr.setEmployee(emp);
        lr.setLeaveType(type);
        lr.setStartDate(start);
        lr.setEndDate(end);
        lr.setTotalDays(days);
        lr.setReason(reason);
        lr.setStatus(status);
        lr.setReviewedBy(reviewer);
        lr.setReviewedAt(reviewer != null ? LocalDateTime.now() : null);
        lr.setReviewerComment(comment);
        leaveRequestRepository.save(lr);
    }

    private void updateUsedBalance(Employee emp, LeaveType type, int year, BigDecimal days) {
        LeaveBalance lb = leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndLeaveYear(emp.getId(), type.getId(), year)
                .orElseGet(() -> new LeaveBalance(emp, type, year, type.getDefaultAnnualQuota()));
        lb.setUsedDays(lb.getUsedDays().add(days));
        leaveBalanceRepository.save(lb);
    }

    private void seedSalariesAndSamplePayroll() {
        if (salaryRepository.count() > 0) {
            return;
        }
        List<Employee> employees = employeeRepository.findByStatusOrderByEmployeeCodeAsc(EmployeeStatus.ACTIVE);
        if (employees.size() < 12) {
            return;
        }

        // Salary bands designed to exercise EVERY payroll rule:
        // - Gross <= 21,000 -> ESI (0.75% / 3.25%) applies
        // - Basic <= 15,000 & Gross > 21,000 -> uncapped PF, no ESI
        // - Basic > 15,000 -> PF wage ceiling capped at 15,000 + progressive TDS
        String[][] bands = {
                {"EMP001", "32000", "12800", "3200", "8000"},  // Gross 56,000 (PF cap + TDS)
                {"EMP002", "38000", "15200", "3800", "9000"},  // Gross 66,000 (PF cap + TDS)
                {"EMP003", "22000", "8800",  "2200", "5000"},  // Gross 38,000 (PF cap + TDS)
                {"EMP004", "50000", "20000", "5000", "15000"}, // Gross 90,000 (PF cap + higher TDS)
                {"EMP005", "28000", "11200", "2800", "6000"},  // Gross 48,000 (PF cap + TDS)
                {"EMP006", "14000", "5600",  "1400", "3000"},  // Gross 24,000 (no ESI, uncapped PF)
                {"EMP007", "10500", "4200",  "1500", "2800"},  // Gross 19,000 (ESI + LOP demo!)
                {"EMP008", "12500", "5000",  "1500", "2000"},  // Gross 21,000 (exact ESI boundary!)
                {"EMP009", "14500", "5800",  "1700", "3000"},  // Gross 25,000 (no ESI, uncapped PF)
                {"EMP010", "24000", "9600",  "2400", "6000"},  // Gross 42,000 (PF cap + TDS)
                {"EMP011", "9500",  "3800",  "1200", "2500"},  // Gross 17,000 (ESI applies)
                {"EMP012", "18000", "7200",  "1800", "4000"}   // Gross 31,000 (PF cap + small TDS)
        };

        Map<String, Employee> byCode = employees.stream()
                .collect(Collectors.toMap(Employee::getEmployeeCode, e -> e));
        LocalDate effective = LocalDate.now().withDayOfMonth(1).minusMonths(2);

        for (String[] b : bands) {
            Employee emp = byCode.get(b[0]);
            if (emp == null) continue;
            SalaryStructure ss = new SalaryStructure();
            ss.setEmployee(emp);
            ss.setBasicPay(new BigDecimal(b[1]));
            ss.setHra(new BigDecimal(b[2]));
            ss.setDa(new BigDecimal(b[3]));
            ss.setAllowances(new BigDecimal(b[4]));
            ss.setEffectiveFrom(effective);
            salaryRepository.save(ss);
        }
        log.info("Seeded {} sample salary structures.", bands.length);

        User hrUser = userRepository.findByUsername("hr.manager").orElse(null);
        YearMonth prevMonth = YearMonth.now().minusMonths(1);
        if (hrUser != null && !payrollRunRepository.existsByPayMonthAndPayYear(prevMonth.getMonthValue(), prevMonth.getYear())) {
            var draft = payrollService.generateDraftRunInternal(prevMonth.getYear(), prevMonth.getMonthValue(), hrUser);
            payrollService.finalizeRunInternal(draft.getId(), hrUser);
            log.info("Seeded finalized payroll run for {}/{}.", prevMonth.getMonthValue(), prevMonth.getYear());
        }
    }

    private Employee buildEmp(String code, String firstName, String lastName, String email, String phone,
                              LocalDate dob, LocalDate doj, Gender gender, String address,
                              Department dept, Designation desig, String bankName, String last4, String pan, User user) {
        Employee e = new Employee();
        e.setEmployeeCode(code);
        e.setFirstName(firstName);
        e.setLastName(lastName);
        e.setEmail(email);
        e.setPhone(phone);
        e.setDateOfBirth(dob);
        e.setDateOfJoining(doj);
        e.setGender(gender);
        e.setAddress(address);
        e.setDepartment(dept);
        e.setDesignation(desig);
        e.setStatus(EmployeeStatus.ACTIVE);
        e.setBankName(bankName);
        e.setBankAccountLast4(last4);
        e.setPanMasked(pan);
        e.setUser(user);
        return e;
    }
}
