package op.otv;

import java.io.*;
import java.net.*;
import java.util.*;

public class OCLIENT implements Runnable {
    public static void main(String[] args) {
        new Thread(new OCLIENT(), "Operator").start();
    }

    // Retry only the field that failed.
    private String ask(Scanner keys, String field, String pattern, String sample) {
        while (true) {
            System.out.print(field + " > ");
            if (!keys.hasNextLine()) return "EXIT";
            String value = keys.nextLine().trim().toUpperCase(Locale.ROOT);
            if (value.equals("EXIT") || value.matches(pattern)) return value;
            if (value.isEmpty()) System.out.println(field + " is required.");
            else System.out.println("Use the format " + sample + ".");
        }
    }

    public void run() {
        Scanner keys = new Scanner(System.in);
        System.out.println("OTV enquiries  /  EXIT to finish");
        while (true) {
            String id = ask(keys, "Licence", "L[0-9]{3}", "L001");
            if (id.equals("EXIT")) return;
            String code = ask(keys, "Violation code", "V[0-9]{2}", "V01");
            if (code.equals("EXIT")) return;
            // A fresh socket carries one complete enquiry.
            try (Socket s = new Socket("127.0.0.1", 5000);
                 DataOutputStream out = new DataOutputStream(s.getOutputStream());
                 DataInputStream in = new DataInputStream(s.getInputStream())) {
                s.setSoTimeout(20000);
                out.writeUTF(id);
                out.writeUTF(code);
                out.flush();
                System.out.println(in.readUTF());
            } catch (SocketTimeoutException ex) {
                System.out.println("Response timed out.");
            } catch (IOException ex) {
                System.out.println("Server unavailable.");
            }
        }
    }
}
