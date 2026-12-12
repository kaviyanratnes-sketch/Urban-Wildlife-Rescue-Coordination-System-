package wildliferescue.model;

import wildliferescue.exception.InvalidInputException;

/** A member of the public who reports an animal in trouble. */
public class Reporter extends Person {

    private String phone;
    private String email;

    public Reporter(String name, String phone, String email) throws InvalidInputException {
        super(name);
        checkPhone(phone);
        checkEmail(email);
        this.phone = phone.trim();
        this.email = email == null ? "" : email.trim();
    }

    // a phone number needs 7 to 15 digits; spaces, dashes and a leading + are allowed
    public static void checkPhone(String phone) throws InvalidInputException {
        if (phone == null) {
            throw new InvalidInputException("Phone number is required");
        }
        int digits = 0;
        for (int i = 0; i < phone.length(); i++) {
            char c = phone.charAt(i);
            if (Character.isDigit(c)) {
                digits++;
            } else if (c != ' ' && c != '-' && !(c == '+' && i == 0)) {
                throw new InvalidInputException("Phone number has an invalid character: " + c);
            }
        }
        if (digits < 10 || digits > 10) {
            throw new InvalidInputException("Phone number must have 10 digits");
        }
    }

    // the email is optional, but if it is given it must look like name@site.com
    public static void checkEmail(String email) throws InvalidInputException {
        if (email == null || email.trim().isEmpty()) {
            return;
        }
        String e = email.trim();
        int at = e.indexOf('@');
        if (at < 1 || e.indexOf('.', at) < at + 2 || e.endsWith(".") || e.contains(" ")) {
            throw new InvalidInputException("Invalid email address: " + e);
        }
    }

    public String getPhone() {
        return phone;
    }

    public String getEmail() {
        return email;
    }

    @Override
    public String getRole() {
        return "Reporter";
    }
}
