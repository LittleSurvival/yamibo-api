package io.github.littlesurvival.rest

import io.github.littlesurvival.rest.forum.ajax.getpost.GetPostApi
import io.github.littlesurvival.rest.forum.forumdisplay.ForumDisplayApi
import io.github.littlesurvival.rest.forum.image.ImageApi
import io.github.littlesurvival.rest.forum.index.ForumIndexApi
import io.github.littlesurvival.rest.forum.misc.comment.CommentApi
import io.github.littlesurvival.rest.forum.misc.rate.RateApi
import io.github.littlesurvival.rest.forum.misc.viewratings.ViewRatingsApi
import io.github.littlesurvival.rest.forum.misc.viewvote.ViewVoteApi
import io.github.littlesurvival.rest.forum.misc.votepoll.VotePollApi
import io.github.littlesurvival.rest.forum.post.edit.EditPostApi
import io.github.littlesurvival.rest.forum.post.newthread.NewThreadApi
import io.github.littlesurvival.rest.forum.post.reply.ReplyApi
import io.github.littlesurvival.rest.forum.redirect.findpost.FindPostApi
import io.github.littlesurvival.rest.forum.viewthread.ViewThreadApi
import io.github.littlesurvival.rest.home.space.blog.BlogApi
import io.github.littlesurvival.rest.home.space.favorite.FavoriteApi
import io.github.littlesurvival.rest.home.space.friend.FriendApi
import io.github.littlesurvival.rest.home.space.notice.NoticeApi
import io.github.littlesurvival.rest.home.space.pm.PrivateMessageApi
import io.github.littlesurvival.rest.home.space.profile.ProfileApi
import io.github.littlesurvival.rest.home.space.thread.SpaceThreadApi
import io.github.littlesurvival.rest.home.spacecp.appsession.AppSessionApi
import io.github.littlesurvival.rest.home.spacecp.blog.BlogMutationApi
import io.github.littlesurvival.rest.home.spacecp.comment.BlogCommentApi
import io.github.littlesurvival.rest.home.spacecp.favorite.FavoriteMutationApi
import io.github.littlesurvival.rest.home.spacecp.friend.AddFriendApi
import io.github.littlesurvival.rest.home.spacecp.pm.SendPrivateMessageApi
import io.github.littlesurvival.rest.home.spacecp.swfupload.AlbumUploadApi
import io.github.littlesurvival.rest.misc.tag.TagApi
import io.github.littlesurvival.rest.search.forum.ForumSearchApi

/** Names follow the plugin script/mod/selector hierarchy. Every leaf fixes its HTTP methods. */
class ForumApi internal constructor(transport: RestTransport) {
    val ajax = ForumAjaxApi(transport)
    val index = ForumIndexApi(transport)
    val forumdisplay = ForumDisplayApi(transport)
    val image = ImageApi(transport)
    val viewthread = ViewThreadApi(transport)
    val post = ForumPostApi(transport)
    val redirect = ForumRedirectApi(transport)
    val misc = ForumMiscApi(transport)
}

class ForumAjaxApi internal constructor(transport: RestTransport) {
    val getpost = GetPostApi(transport)
}

class ForumMiscApi internal constructor(transport: RestTransport) {
    val comment = CommentApi(transport)
    val rate = RateApi(transport)
    val viewratings = ViewRatingsApi(transport)
    val viewvote = ViewVoteApi(transport)
    val votepoll = VotePollApi(transport)
}

class ForumRedirectApi internal constructor(transport: RestTransport) {
    val findpost = FindPostApi(transport)
}

class SearchApi internal constructor(transport: RestTransport) {
    val forum = ForumSearchApi(transport)
}

class MiscApi internal constructor(transport: RestTransport) {
    val tag = TagApi(transport)
}

class ForumPostApi internal constructor(transport: RestTransport) {
    val edit = EditPostApi(transport)
    val newthread = NewThreadApi(transport)
    val reply = ReplyApi(transport)
}

class HomeApi internal constructor(transport: RestTransport) {
    val space = HomeSpaceApi(transport)
    val spacecp = HomeSpacecpApi(transport)
}

class HomeSpaceApi internal constructor(transport: RestTransport) {
    val blog = BlogApi(transport)
    val profile = ProfileApi(transport)
    val thread = SpaceThreadApi(transport)
    val favorite = FavoriteApi(transport)
    val friend = FriendApi(transport)
    val notice = NoticeApi(transport)
    val pm = PrivateMessageApi(transport)
}

class HomeSpacecpApi internal constructor(transport: RestTransport) {
    val appsession = AppSessionApi(transport)
    val swfupload = AlbumUploadApi(transport)
    val blog = BlogMutationApi(transport)
    val favorite = FavoriteMutationApi(transport)
    val friend = AddFriendApi(transport)
    val comment = BlogCommentApi(transport)
    val pm = SendPrivateMessageApi(transport)
}
