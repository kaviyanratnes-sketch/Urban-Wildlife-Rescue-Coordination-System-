package wildliferescue.util;

import java.io.File;
import java.io.IOException;
import java.util.logging.FileHandler;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/** Sets up the log file. Messages are written to logs/rescue.log, not to the console. */
public class AppLogger {

    private static Logger logger;

    public static synchronized Logger getLogger() {
        if (logger == null) {
            logger = Logger.getLogger("wildliferescue");
            logger.setUseParentHandlers(false);   // keeps log messages out of the console
            try {
                new File("logs").mkdirs();
                System.setProperty("java.util.logging.SimpleFormatter.format",
                        "%1$tF %1$tT %4$s: %5$s%n");
                FileHandler handler = new FileHandler("logs/rescue.log", true);
                handler.setFormatter(new SimpleFormatter());
                logger.addHandler(handler);
            } catch (IOException e) {
                System.out.println("Could not open the log file: " + e.getMessage());
            }
        }
        return logger;
    }
}
