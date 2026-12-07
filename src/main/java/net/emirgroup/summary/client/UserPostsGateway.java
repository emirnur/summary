package net.emirgroup.summary.client;

import net.emirgroup.summary.model.Post;
import net.emirgroup.summary.model.User;

import java.util.List;

public interface UserPostsGateway {

    User getUser(long id);

    List<Post> getPosts(long id);

}
