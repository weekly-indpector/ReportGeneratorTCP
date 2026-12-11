import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.util.Scanner;

public class Client {

    private static final int DEFAULT_PORT = 5003;

    private static final Path DOWNLOAD_DIRECTORY =
            Paths.get("downloads").toAbsolutePath().normalize();

    public static void main(String[] args) {

        Scanner scanner = new Scanner(System.in);

        String serverIP;
        int port = DEFAULT_PORT;
        String filename;

        System.out.println("====================================");
        System.out.println("       REPORT GENERATOR CLIENT");
        System.out.println("====================================");

        if (args.length >= 1) {
            serverIP = args[0];
        } else {
            System.out.print("Enter server IP address: ");
            serverIP = scanner.nextLine().trim();
        }

        if (args.length >= 2) {
            filename = args[1];
        } else {
            System.out.print("Enter report filename: ");
            filename = scanner.nextLine().trim();
        }

        if (args.length >= 3) {
            try {
                port = Integer.parseInt(args[2]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port number.");
                return;
            }
        }

        if (filename.isBlank()
                || !Paths.get(filename).getFileName()
                        .toString().equals(filename)) {

            System.out.println("Invalid filename.");
            return;
        }

        try {
            Files.createDirectories(DOWNLOAD_DIRECTORY);

            // socket() and connect()
            try (Socket socket = new Socket(serverIP, port)) {

                System.out.println("\nConnected to server: "
                        + serverIP + ":" + port);

                DataOutputStream output = new DataOutputStream(
                        socket.getOutputStream());

                DataInputStream input = new DataInputStream(
                        socket.getInputStream());

                // write(): Send requested filename
                output.writeUTF(filename);
                output.flush();

                System.out.println("Request sent to server.");
                System.out.println("Waiting for response...");

                // read(): Receive server response
                boolean fileAvailable = input.readBoolean();

                if (!fileAvailable) {
                    System.out.println("Server response: "
                            + input.readUTF());
                    return;
                }

                long fileSize = input.readLong();

                Path destination =
                        DOWNLOAD_DIRECTORY.resolve(filename);

                // Receive file contents
                try (OutputStream fileOutput =
                             Files.newOutputStream(destination)) {

                    byte[] buffer = new byte[4096];

                    long remaining = fileSize;

                    while (remaining > 0) {

                        int bytesRead = input.read(
                                buffer,
                                0,
                                (int) Math.min(buffer.length, remaining)
                        );

                        if (bytesRead == -1) {
                            throw new EOFException(
                                    "Connection ended before file transfer completed."
                            );
                        }

                        fileOutput.write(buffer, 0, bytesRead);
                        remaining -= bytesRead;
                    }
                }

                System.out.println("\n====================================");
                System.out.println("     DOWNLOAD COMPLETED");
                System.out.println("====================================");

                System.out.println("File: " + filename);
                System.out.println("Size: " + fileSize + " bytes");
                System.out.println("Saved at: " + destination);

            }

        } catch (ConnectException e) {
            System.out.println(
                    "Unable to connect. Is the server running?"
            );

        } catch (IOException e) {
            System.out.println(
                    "Communication error: " + e.getMessage()
            );
        }
    }
}
