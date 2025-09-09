import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class Broker {
    public static void main(String[] args) {
        int BrokerPort = 10000;
        String StoragePath = "C:\\Users\\Iaroslav-DELL\\Desktop\\UTM\\PAD\\Lab 1\\Broker Storage";
        File StorageDirectory = new File(StoragePath);
        if (!StorageDirectory.exists()) StorageDirectory.mkdirs();
        File StorageFile = new File(StorageDirectory, "messages.txt");

        // Map pentru Receiveri: socket -> PrintWriter
        Map<Socket, PrintWriter> receivers = new ConcurrentHashMap<>();
        Map<Socket, String> subjects = new ConcurrentHashMap<>();

        try (ServerSocket serverSocket = new ServerSocket(BrokerPort);
             FileWriter fw = new FileWriter(StorageFile, true);
             PrintWriter fileWriter = new PrintWriter(fw, true)) {

            System.out.println("Brokerul e pornit pe portul: " + BrokerPort);

            while (true) {
                Socket clientSocket = serverSocket.accept();
                System.out.println("Client nou cu adresa: " + clientSocket.getInetAddress());

                Thread clientHandler = new Thread(() -> {
                    try (BufferedReader reader = new BufferedReader(new InputStreamReader(clientSocket.getInputStream()));
                         PrintWriter writer = new PrintWriter(clientSocket.getOutputStream(), true)) {

                        String firstLine = reader.readLine();
                        if (firstLine == null) {
                            clientSocket.close();
                            return;
                        }

                        if (firstLine.contains("\"role\": \"RECEIVER\"")) {
                            String subject = extractField(firstLine, "subject");
                            receivers.put(clientSocket, writer);
                            subjects.put(clientSocket, subject);
                            System.out.println("Receiver conectat pentru subiect: " + subject);

                            // Ascultare thread pentru eventuale comenzi viitoare
                            while (true) {
                                Thread.sleep(1000);
                            }

                        } else if (firstLine.contains("\"role\": \"SENDER\"")) {
                            System.out.println("Sender conectat");

                            // Primește mesajele de la Sender
                            String line;
                            while ((line = reader.readLine()) != null) {
                                handleSenderMessage(line, receivers, subjects, fileWriter);
                            }
                            System.out.println("Sender s-a deconectat.");

                        } else {
                            System.out.println("Client necunoscut, deconectare");
                            clientSocket.close();
                        }

                    } catch (Exception e) {
                        e.printStackTrace();
                    } finally {
                        receivers.remove(clientSocket);
                        subjects.remove(clientSocket);
                        try { clientSocket.close(); } catch (Exception ignore) {}
                    }
                });

                clientHandler.start();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String extractField(String json, String field) {
        String pattern = "\"" + field + "\":\\s*\"([^\"]*)\"";
        java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(pattern).matcher(json);
        if (matcher.find()) return matcher.group(1);
        return "";
    }

    private static void handleSenderMessage(String msg,
                                            Map<Socket, PrintWriter> receivers,
                                            Map<Socket, String> subjects,
                                            PrintWriter fileWriter) {
        System.out.println("Mesaj primit: " + msg);

        synchronized (fileWriter) {
            fileWriter.println(msg);
        }

        String subject = extractField(msg, "subject");

        for (Map.Entry<Socket, PrintWriter> entry : receivers.entrySet()) {
            Socket sock = entry.getKey();
            PrintWriter writer = entry.getValue();
            String sub = subjects.get(sock);
            if (sub != null && sub.equals(subject)) {
                writer.println(msg);
            }
        }
    }
}
