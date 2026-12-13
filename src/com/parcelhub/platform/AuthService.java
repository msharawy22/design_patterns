package com.parcelhub.platform;

import com.parcelhub.core.DataStore;
import com.parcelhub.model.Administrator;
import com.parcelhub.model.Customer;
import com.parcelhub.model.DispatchStaff;
import com.parcelhub.model.Merchant;
import com.parcelhub.model.Role;
import com.parcelhub.model.User;

/** Login and account creation. Self-registration is limited to merchants and customers. */
public class AuthService {
    private final DataStore store = DataStore.getInstance();

    public User login(String username, String password) {
        User u = store.findUser(username == null ? "" : username.trim());
        if (u == null || !u.checkPassword(password)) {
            throw new IllegalArgumentException("Wrong username or password.");
        }
        if (!u.isActive()) {
            throw new IllegalArgumentException("This account has been deactivated by an administrator.");
        }
        store.audit(u.getUsername(), "Login", "OK");
        return u;
    }

    public User registerSelf(Role role, String username, String password, String fullName, String email, String phone, String company) {
        if (role != Role.MERCHANT && role != Role.CUSTOMER) {
            throw new IllegalArgumentException("Only merchant and customer accounts can be self-registered.");
        }
        return createUser(role, username, password, fullName, email, phone, company);
    }

    public User createUser(Role role, String username, String password, String fullName, String email, String phone, String company) {
        if (username == null || !username.trim().matches("[A-Za-z0-9._-]{3,20}")) {
            throw new IllegalArgumentException("Username must be 3-20 letters, digits, '.', '_' or '-'.");
        }
        if (store.findUser(username.trim()) != null) throw new IllegalArgumentException("Username already taken.");
        if (fullName == null || fullName.trim().isEmpty()) throw new IllegalArgumentException("Full name is required.");
        if (email == null || !email.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) throw new IllegalArgumentException("Valid e-mail is required.");
        if (store.findUserByEmail(email).isPresent()) throw new IllegalArgumentException("E-mail already registered.");
        if (phone == null || !phone.matches("01[0125]\\d{8}")) throw new IllegalArgumentException("Phone must be an 11-digit Egyptian mobile.");
        String id = store.nextId("USR");
        String u = username.trim();
        User user;
        switch (role) {
            case MERCHANT:
                user = new Merchant(id, u, password, fullName.trim(), email, phone, company == null || company.isEmpty() ? fullName : company);
                break;
            case DISPATCH:
                user = new DispatchStaff(id, u, password, fullName.trim(), email, phone);
                break;
            case ADMIN:
                user = new Administrator(id, u, password, fullName.trim(), email, phone);
                break;
            default:
                user = new Customer(id, u, password, fullName.trim(), email, phone);
        }
        store.getUsers().add(user);
        store.audit(u, "Account created (" + role + ")", "OK");
        return user;
    }
}
