import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.Scanner;
import java.util.UUID;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Sender {
    public static void main(String[] args) {
        // Variabile constante
        String BrokerAddress = "localhost";
        int BrokerPort = 10000;

        Socket socket = null;

        // Conectarea permanenta la Broker
        while (socket == null) {
            Socket tempSocket = null;
            try {
                tempSocket = new Socket();
                tempSocket.connect(new InetSocketAddress(BrokerAddress, BrokerPort), 3000);
                socket = tempSocket;
                System.out.println("Conectiunea a fost realizata");
            } catch (Exception e) {
                System.out.println("Broker-ul e deconectat, astepati 3 secunde");
                try { Thread.sleep(3000); } catch (InterruptedException ie) {}
                if (tempSocket != null && !tempSocket.isClosed()) {
                    try { tempSocket.close(); } catch (Exception ignore) {}
                }
            }
        }

        try (OutputStream out = socket.getOutputStream(); // Flux de trimitere date la Broker
             PrintWriter writer = new PrintWriter(out, true); // PrintWriter cu auto-flush
             Scanner sc = new Scanner(System.in)) { // Flux de citire date de la tastatura (subject, text)

            // Handshake catre Broker
            writer.println("{ \"role\": \"SENDER\" }");

            while (true) {
                System.out.print("subject: ");
                final String subject = sc.nextLine().trim();

                System.out.print("text: ");
                final String text = sc.nextLine().trim();

                String MessageID = UUID.randomUUID().toString();
                LocalDateTime now = LocalDateTime.now();
                String MessageTime = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

                // Construirea mesajului JSON pe o singură linie
                String Message = "{ \"id\": \"" + MessageID + "\", " +
                        "\"subject\": \"" + escapeJson(subject) + "\", " +
                        "\"text\": \"" + escapeJson(text) + "\", " +
                        "\"time\": \"" + MessageTime + "\" }";

                writer.println(Message);
                System.out.println("Mesajul a fost transmis catre Broker:\n" + Message);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Escaparea JSON
    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
