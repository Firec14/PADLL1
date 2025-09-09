using System;
using System.IO;
using System.Net.Sockets;
using System.Text;
using System.Text.Json;
using System.Threading;

class Sender
{
    static void Main()
    {
        string brokerAddress = "127.0.0.1";
        int brokerPort = 10000;
        TcpClient client = null;

        // Conectare permanentă
        while (client == null)
        {
            try
            {
                client = new TcpClient();
                client.Connect(brokerAddress, brokerPort);
                Console.WriteLine("Conexiunea a fost realizată");
            }
            catch
            {
                Console.WriteLine("Broker-ul e deconectat, așteptați 3 secunde...");
                Thread.Sleep(3000);
                client = null;
            }
        }

        using (var stream = client.GetStream())
        using (var writer = new StreamWriter(stream, Encoding.UTF8) { AutoFlush = true })
        using (var reader = new StreamReader(stream, Encoding.UTF8))
        {
            // Handshake
            writer.WriteLine("{ \"role\": \"SENDER\" }");

            while (true)
            {
                Console.Write("subject: ");
                string subject = Console.ReadLine().Trim();

                Console.Write("text: ");
                string text = Console.ReadLine().Trim();

                var message = new
                {
                    id = Guid.NewGuid().ToString(),
                    subject = subject,
                    text = text,
                    time = DateTime.Now.ToString("yyyy-MM-dd HH:mm:ss")
                };

                string json = JsonSerializer.Serialize(message);
                writer.WriteLine(json);

                Console.WriteLine("Mesaj trimis către Broker:\n" + json);
            }
        }
    }
}