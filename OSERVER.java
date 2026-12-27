package op.otv;

import java.io.*;
import java.net.*;
import java.sql.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Scanner;

public class OSERVER implements Runnable {
    private final Socket socket;
    private final String password;

    OSERVER(Socket socket, String password) {
        this.socket = socket;
        this.password = password;
    }

    public static void main(String[] args) throws IOException {
        String pass = System.getenv("OTV_PASSWORD");
        if (pass == null || pass.isBlank()) {
            if (System.console() != null) {
                pass = new String(System.console().readPassword("OTV password: "));
            } else {
                System.out.print("OTV password (visible in IDE): ");
                pass = new Scanner(System.in).nextLine();
            }
        }
        try (ServerSocket listener = new ServerSocket(5000, 50,
                InetAddress.getByName("127.0.0.1"))) {
            System.out.println("OTV listening on 127.0.0.1:5000");
            int id = 0;
            while (true) {
                Socket user = listener.accept();
                // Keep accepting while this worker reads its own request.
                String label = "Enquiry " + (++id);
                System.out.println(label + " accepted");
                new Thread(new OSERVER(user, pass), label).start();
            }
        }
    }

    public void run() {
        String label = Thread.currentThread().getName();
        try (Socket s = socket;
             DataInputStream in = new DataInputStream(s.getInputStream());
             DataOutputStream out = new DataOutputStream(s.getOutputStream())) {
            s.setSoTimeout(15000);
            String licence = in.readUTF();
            String code = in.readUTF();
            String reply;
            try {
                reply = lookup(licence, code);
            } catch (SQLException ex) {
                System.err.println(label + " SQL state " + ex.getSQLState());
                reply = "Database unavailable.";
            }
            out.writeUTF(reply);
            out.flush();
            System.out.println(label + " answered " + licence + " " + code);
        } catch (IOException ex) {
            System.err.println(label + " interrupted: " + ex.getMessage());
        }
    }

    private String lookup(String licence, String code) throws SQLException {
        if (!licence.matches("L[0-9]{3}")) return "Invalid licence.";
        if (!code.matches("V[0-9]{2}")) return "Invalid violation code.";

        String url = "jdbc:derby://localhost:1527/OTV";
        String driver = "SELECT * FROM OTV.DRIVER WHERE LICENSE_NUMBER = ?";
        String offence = "SELECT * FROM OTV.VIOLATION WHERE VIOLATION_CODE = ?";
        // Bind each identifier to its own query.
        try (Connection db = DriverManager.getConnection(url, "OTV", password);
             PreparedStatement a = db.prepareStatement(driver);
             PreparedStatement b = db.prepareStatement(offence)) {
            a.setString(1, licence);
            b.setString(1, code);
            try (ResultSet d = a.executeQuery(); ResultSet v = b.executeQuery()) {
                if (!d.next()) return "Licence not found.";
                if (!v.next()) return "Violation code not found.";
                int history = d.getInt("VIOLATION_COUNT");
                return licence + " / " + d.getString("DRIVER_NAME")
                    + " / age " + d.getInt("AGE") + " / " + d.getString("LICENSE_TYPE")
                    + "\nPrevious violations: " + history
                    + "\n" + code + " / " + v.getString("VIOLATION_DESCRIPTION")
                    + "\n" + assess(history, v.getInt("BASE_PENALTY_POINTS"),
                                     v.getBigDecimal("BASE_FINE"));
            }
        }
    }

    static String assess(int history, int base, BigDecimal fine) {
        // Convert the count before adding it to the offence points.
        int extra = history == 0 ? 0 : history <= 2 ? 1 : history <= 4 ? 2 : 3;
        int total = base + extra;
        int rate;
        String status, advice;
        if (total <= 2) {
            rate = 0;
            status = "Safe";
            advice = "No further action required.";
        } else if (total <= 5) {
            rate = 10;
            status = "Caution";
            advice = "Attend one hour of compulsory counselling.";
        } else if (total <= 8) {
            rate = 20;
            status = "High Risk";
            advice = "Attend compulsory road safety training.";
        } else {
            rate = 30;
            status = "Critical";
            advice = "Legal review and one day of detention.";
        }
        fine = fine.setScale(3, RoundingMode.HALF_UP);
        BigDecimal add = fine.multiply(BigDecimal.valueOf(rate, 2))
                             .setScale(3, RoundingMode.HALF_UP);
        return "Points: " + base + " base + " + extra + " extra = " + total
            + "\nBase fine: OMR " + fine
            + "\nAdjustment: " + rate + "% / OMR " + add
            + "\nFinal fine: OMR " + fine.add(add)
            + "\nStatus: " + status + "\nAction: " + advice;
    }
}
