import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class Receiver {
    public static void main(String[] args) {
        String BrokerAddress = "localhost";
        int BrokerPort = 10000;

        try (Socket socket = new Socket(BrokerAddress, BrokerPort);
             PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             Scanner sc = new Scanner(System.in)) {

            System.out.print("Introduceti subiectul ce va intereseaza: ");
            String subject = sc.nextLine().trim();

            System.out.print("Introduceti identificatorul unic: ");
            String id = sc.nextLine().trim();

            String initMessage = "{ \"role\": \"RECEIVER\", \"id\": \"" + id + "\", \"subject\": \"" + subject + "\" }";
            out.println(initMessage);
            System.out.println("Trimis la Broker: " + initMessage);

            // Thread care primește permanent mesaje de la Broker
            Thread listenThread = new Thread(() -> {
                try {
                    String line;
                    System.out.println("Aștept mesaje cu subject = " + subject + "...");
                    while ((line = in.readLine()) != null) {
                        System.out.println("Mesaj primit: " + line);
                    }
                } catch (IOException e) {
                    System.out.println("Conexiunea cu Broker-ul s-a întrerupt.");
                }
            });
            listenThread.start();

            // Thread-ul principal poate doar să aștepte
            listenThread.join();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
