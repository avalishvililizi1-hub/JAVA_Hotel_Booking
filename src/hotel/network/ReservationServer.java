package hotel.network;

import hotel.model.Reservation;
import hotel.service.ReservationService;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Simple TCP server for querying reservations over the network.
 * Demonstrates: network programming with ServerSocket, multithreading (one thread per client).
 *
 * Protocol:
 *   Client sends: "LIST" or "FIND <id>" or "EXIT"
 *   Server responds with reservation data, then "END"
 */
public class ReservationServer implements Runnable {

    private static final Logger LOGGER = Logger.getLogger(ReservationServer.class.getName());
    public static final int PORT = 9090;

    private final ReservationService reservationService;
    private ServerSocket serverSocket;
    private volatile boolean running = false;

    public ReservationServer(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @Override
    public void run() {
        try {
            serverSocket = new ServerSocket(PORT);
            running = true;
            LOGGER.info("Reservation server started on port " + PORT);
            while (running) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    Thread clientThread = new Thread(new ClientHandler(clientSocket, reservationService),
                            "ClientHandler-" + clientSocket.getPort());
                    clientThread.setDaemon(true);
                    clientThread.start();
                } catch (SocketException e) {
                    if (running) LOGGER.log(Level.WARNING, "Socket error.", e);
                }
            }
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Server failed to start on port " + PORT, e);
        }
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Error closing server socket.", e);
        }
    }

    public boolean isRunning() { return running; }

    // ─────────────── Per-client handler ───────────────

    private static class ClientHandler implements Runnable {

        private final Socket socket;
        private final ReservationService service;

        ClientHandler(Socket socket, ReservationService service) {
            this.socket = socket;
            this.service = service;
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                 PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true)) {

                out.println("Welcome to Hotel Reservation Server. Commands: LIST | FIND <id> | EXIT");
                String line;
                while ((line = in.readLine()) != null) {
                    line = line.trim();
                    if ("EXIT".equalsIgnoreCase(line)) {
                        out.println("Goodbye.");
                        break;
                    } else if ("LIST".equalsIgnoreCase(line)) {
                        List<Reservation> all = service.getAllReservations();
                        if (all.isEmpty()) {
                            out.println("No reservations found.");
                        } else {
                            all.forEach(r -> out.println(r.toString()));
                        }
                        out.println("END");
                    } else if (line.toUpperCase().startsWith("FIND ")) {
                        String id = line.substring(5).trim();
                        Reservation r = service.getReservationById(id);
                        if (r != null) {
                            out.println(r.toString());
                        } else {
                            out.println("NOT FOUND: " + id);
                        }
                        out.println("END");
                    } else {
                        out.println("Unknown command. Try: LIST | FIND <id> | EXIT");
                    }
                }
            } catch (IOException e) {
                LOGGER.log(Level.WARNING, "Client handler error.", e);
            } finally {
                try { socket.close(); } catch (IOException ignored) {}
            }
        }
    }
}
