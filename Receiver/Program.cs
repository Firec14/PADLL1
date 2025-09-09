using System;
using System.IO;
using System.Net.Sockets;
using System.Text;
using System.Threading;

class Receiver
{
    static void Main()
    {
        string brokerAddress = "127.0.0.1";
        int brokerPort = 10000;

        Console.Write("Introdu subiectul ce te interesează: ");
        string subject = Console.ReadLine().Trim();

        Console.Write("Introdu identificatorul unic: ");
        string id = Console.ReadLine().Trim();

        using var client = new TcpClient(brokerAddress, brokerPort);
        using var stream = client.GetStream();
        using var writer = new StreamWriter(stream, Encoding.UTF8) { AutoFlush = true };
        using var reader = new StreamReader(stream, Encoding.UTF8);

        string initMessage = "{ \"role\": \"RECEIVER\", \"id\": \"" + id + "\", \"subject\": \"" + subject + "\" }";
        writer.WriteLine(initMessage);
        Console.WriteLine("Trimis la Broker: " + initMessage);

        Thread listenThread = new Thread(() =>
        {
            try
            {
                string line;
                Console.WriteLine("Aștept mesaje cu subject = " + subject + "...");
                while ((line = reader.ReadLine()) != null)
                {
                    Console.WriteLine("Mesaj primit: " + line);
                }
            }
            catch
            {
                Console.WriteLine("Conexiunea cu Broker-ul s-a întrerupt.");
            }
        });

        listenThread.Start();
        listenThread.Join();
    }
}