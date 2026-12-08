package domain;

public class User extends Entity<Long> {
    private String firstName;
    private String lastName;
    public User(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
    }
    public String getFirstName() {
        return firstName;
    }
    public String getLastName() {
        return lastName;
    }
    @Override
    public String toString() {
        return "User{id="+getId()+", firstName="+firstName+", lastName="+lastName+"}";
    }
}
