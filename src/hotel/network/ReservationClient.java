package hotel.network;

import java.io.*;
import java.net.Socket;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * TCP client that communicates with ReservationServer.
 * Demonstrates: network programming with Socket, I/O streams.
 */
public class ReservationClient {

    private static final Logger LOGGER = Logger.getLogger(ReservationClient.class.getName());
    private final String host;
    private final int port;

    public ReservationClient(String host, int port) {
        this.host = host;
        this.port = port;
    }

    /**
     * Sends a command to the server and collects all response lines until "END" or socket close.
     */
    public List<String> sendCommand(String command) {
        List<String> response = new ArrayList<>();
        try (Socket socket = new Socket(host, port);
             BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
             PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream()), true)) {

            in.readLine(); // welcome message
            out.println(command);

            String line;
            while ((line = in.readLine()) != null) {
                if ("END".equals(line) || "Goodbye.".equals(line)) break;
                response.add(line);
            }
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "Client could not connect to server at " + host + ":" + port, e);
            response.add("ERROR: Could not connect to Reservation Server.");
        }
        return response;
    }

    public List<String> listAllReservations() {
        return sendCommand("LIST");
    }

    public List<String> findReservation(String id) {
        return sendCommand("FIND " + id);
    }
}
