package net.emirgroup.summary.client;

import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.User;

import java.util.List;

/**
 * Defines a gateway for retrieving user information and the posts associated with a user.
 */
public interface UserPostsGateway {

    /**
     * Retrieves the user identified by the given id.
     *
     * @param id the identifier of the user to retrieve
     * @return the user for the specified id
     */
    User getUser(long id);

    /**
     * Retrieves the posts associated with the user identified by the given id.
     *
     * @param id the identifier of the user whose posts are to be retrieved
     * @return the list of posts for the specified user, possibly empty
     */
    List<Post> getPosts(long id);

}
