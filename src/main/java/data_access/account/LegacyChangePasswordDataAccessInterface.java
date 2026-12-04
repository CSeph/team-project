package data_access.account;

import entity.account.User;

/**
 * Legacy password-change operation for local user storage.
 */
public interface LegacyChangePasswordDataAccessInterface {
    void changePassword(User user);
}