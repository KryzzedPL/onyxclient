package launcher;

import java.awt.Desktop;
import java.net.URI;

/**
 * Handles Microsoft OAuth2 login flow for premium accounts.
 * Opens the browser with Microsoft login page.
 * Full token exchange would require a registered Azure app client ID.
 */
public class MicrosoftAuth {

    // Microsoft OAuth2 endpoint for Minecraft/Xbox login
    // In a real client you'd register an Azure app and use your own client_id
    private static final String CLIENT_ID = "00000000402b5328"; // Xbox Live client ID (public)
    private static final String REDIRECT_URI = "https://login.live.com/oauth20_desktop.srf";
    private static final String AUTH_URL =
        "https://login.live.com/oauth20_authorize.srf" +
        "?client_id=" + CLIENT_ID +
        "&response_type=code" +
        "&scope=XboxLive.signin%20offline_access" +
        "&redirect_uri=" + REDIRECT_URI;

    /**
     * Opens the Microsoft login page in the default browser.
     * Returns true if browser was opened successfully.
     */
    public static boolean openBrowserLogin() {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(AUTH_URL));
                return true;
            }
        } catch (Exception e) {
            System.err.println("Failed to open browser: " + e.getMessage());
        }
        return false;
    }
}
