package domain.validators;

import domain.Friendship;
import exceptions.ValidationException;

import java.util.ArrayList;
import java.util.List;

public class FriendshipValidator implements Validator<Friendship> {
    @Override
    public void validate(Friendship friendship) {
        if(friendship==null){
            throw new ValidationException("Friendship must not be null");
        }
        List<String> errors=new ArrayList<>();
        Long first=friendship.getFirstUserId();
        Long second=friendship.getSecondUserId();
        if(first==null || second==null){
            errors.add("both ids must not be specified");
        }
        if(first.equals(second)){
            errors.add("Both IDs are the same");
        }
        if(friendship.getDate()==null){
            errors.add("date must not be specified");
        }
        if(!errors.isEmpty()){
            throw new ValidationException("Invalid friendship: "+String.join(", ", errors));
        }
    }
}
