package use_case.account.signup;

/**
 * The sign-up input a failure belongs to, so the screen can show the message next to that box.
 */
public enum SignupField {
    /** The username box, also used for failures that are not about one box. */
    USERNAME,
    /** The password box. */
    PASSWORD,
    /** The "enter password again" box. */
    REPEAT_PASSWORD
}
