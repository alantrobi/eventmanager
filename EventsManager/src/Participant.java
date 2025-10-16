public class Participant extends User {
    private String collegeId;
    private String department;

    public Participant(int id, String name, String email, String collegeId, String department) {
        super(id, name, email);
        this.collegeId = collegeId;
        this.department = department;
    }

    public String getCollegeId() { return collegeId; }
    public String getDepartment() { return department; }
}