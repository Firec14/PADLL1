using System;
using System.Collections.Concurrent;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Text.Json;
using System.Text.RegularExpressions;
using System.Threading;

class Broker
{
    private static ConcurrentDictionary<TcpClient, string> receivers = new();
    private static string storagePath = @"C:\Users\Iaroslav-DELL\Desktop\UTM\PAD\Lab 1\Broker Storage\messages.txt";

    static void Main()
    {
        int brokerPort = 10000;
        Directory.CreateDirectory(Path.GetDirectoryName(storagePath));

        TcpListener server = new TcpListener(IPAddress.Any, brokerPort);
        server.Start();
        Console.WriteLine("Broker-ul rulează pe portul: " + brokerPort);

        while (true)
        {
            var client = server.AcceptTcpClient();
            Console.WriteLine("Client nou: " + client.Client.RemoteEndPoint);

            ThreadPool.QueueUserWorkItem(_ => HandleClient(client));
        }
    }

    private static void HandleClient(TcpClient client)
    {
        using var stream = client.GetStream();
        using var reader = new StreamReader(stream, Encoding.UTF8);
        using var writer = new StreamWriter(stream, Encoding.UTF8) { AutoFlush = true };

        try
        {
            string firstLine = reader.ReadLine();
            if (firstLine == null) return;

            if (firstLine.Contains("\"role\": \"RECEIVER\""))
            {
                string subject = ExtractField(firstLine, "subject");
                receivers[client] = subject;
                Console.WriteLine("Receiver conectat pentru subiect: " + subject);

                while (client.Connected) Thread.Sleep(1000);
            }
            else if (firstLine.Contains("\"role\": \"SENDER\""))
            {
                Console.WriteLine("Sender conectat");
                string line;
                while ((line = reader.ReadLine()) != null)
                {
                    HandleSenderMessage(line);
                }
                Console.WriteLine("Sender s-a deconectat.");
            }
            else
            {
                Console.WriteLine("Client necunoscut.");
                client.Close();
            }
        }
        catch (Exception ex)
        {
            Console.WriteLine("Eroare: " + ex.Message);
        }
        finally
        {
            receivers.TryRemove(client, out _);
            client.Close();
        }
    }

    private static string ExtractField(string json, string field)
    {
        var match = Regex.Match(json, $"\"{field}\"\\s*:\\s*\"([^\"]*)\"");
        return match.Success ? match.Groups[1].Value : "";
    }

    private static void HandleSenderMessage(string msg)
    {
        Console.WriteLine("Mesaj primit: " + msg);
        File.AppendAllText(storagePath, msg + Environment.NewLine);

        string subject = ExtractField(msg, "subject");

        foreach (var kvp in receivers)
        {
            if (kvp.Value == subject)
            {
                try
                {
                    using var writer = new StreamWriter(kvp.Key.GetStream(), Encoding.UTF8, leaveOpen: true) { AutoFlush = true };
                    writer.WriteLine(msg);
                }
                catch
                {
                    // ignorăm receiverul deconectat
                }
            }
        }
    }
}
