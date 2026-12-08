package domain.validators;

import domain.User;
import exceptions.ValidationException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public class UserValidator implements Validator<User> {
    private static final Pattern NAME=Pattern.compile("^\\p{L}+([ '\\-]\\p{L}+)*$");
    @Override
    public void validate(User user) throws ValidationException{
        if(user==null){
            throw new ValidationException("The user must not be null");
        }
        List<String> errors = new ArrayList<>();
        if(user.getId()!=null && user.getId()<=0){
            errors.add("the id must be a positive number");
        }
        checkName("first name",user.getFirstName(),errors);
        checkName("last name",user.getLastName(),errors);
        if(!errors.isEmpty()){
            throw new ValidationException("Invalid user: "+String.join(", ", errors));
        }
    }
    private void checkName(String field, String value, List<String> errors){
        if(value==null||value.isEmpty()){
            errors.add(field+" must not be empty");
        } else if(!NAME.matcher(value).matches()){
            errors.add(field+" must contain only letters");
        }
    }
}
