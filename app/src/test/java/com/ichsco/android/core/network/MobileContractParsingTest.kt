package org.ichoose.app.core.network

import com.google.common.truth.Truth.assertThat
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.junit.Test

class MobileContractParsingTest {
    private val moshi = Moshi.Builder().build()

    @Test
    fun parsesAuthLoginContractShape() {
        val json = """
            {
              "success": true,
              "data": {
                "token": "abc",
                "token_type": "Bearer",
                "abilities": ["mobile:*"],
                "user": {
                  "id": 10,
                  "first_name": "Jane",
                  "last_name": "Doe",
                  "email": "jane@example.com"
                }
              },
              "meta": {}
            }
        """.trimIndent()

        val adapter = moshi.adapter<MobileEnvelope<AuthLoginResponse>>(
            Types.newParameterizedType(MobileEnvelope::class.java, AuthLoginResponse::class.java),
        )

        val parsed = adapter.fromJson(json)

        assertThat(parsed?.success).isTrue()
        assertThat(parsed?.data?.tokenType).isEqualTo("Bearer")
        assertThat(parsed?.data?.abilities).containsExactly("mobile:*")
        assertThat(parsed?.data?.user?.firstName).isEqualTo("Jane")
    }

    @Test
    fun parsesFeedListAsArrayInDataEnvelope() {
        val json = """
            {
              "success": true,
              "data": [
                {
                  "id": 100,
                  "uuid": "u-1",
                  "content": "Post",
                  "is_pinned": false,
                  "created_at": "2026-02-25T00:00:00+00:00",
                  "updated_at": "2026-02-25T00:00:00+00:00",
                  "author": {"id": 10, "first_name": "Jane", "last_name": "Doe"},
                  "likes_count": 1,
                  "comments_count": 2,
                  "liked_by_me": true,
                  "can_edit": true,
                  "can_delete": false,
                  "attachments": []
                }
              ],
              "meta": {"cursor": null, "has_more": false, "updated_after": null}
            }
        """.trimIndent()

        val listType = Types.newParameterizedType(List::class.java, FeedPostDto::class.java)
        val adapter = moshi.adapter<MobileEnvelope<List<FeedPostDto>>>(
            Types.newParameterizedType(MobileEnvelope::class.java, listType),
        )

        val parsed = adapter.fromJson(json)

        assertThat(parsed?.success).isTrue()
        assertThat(parsed?.data).hasSize(1)
        assertThat(parsed?.data?.first()?.content).isEqualTo("Post")
        assertThat(parsed?.data?.first()?.likedByMe).isTrue()
    }

    @Test
    fun parsesUnreadSummaryContractShape() {
        val json = """
            {
              "success": true,
              "data": {
                "total_unread": 2,
                "conversations": 1
              }
            }
        """.trimIndent()

        val adapter = moshi.adapter<MobileEnvelope<UnreadSummaryDto>>(
            Types.newParameterizedType(MobileEnvelope::class.java, UnreadSummaryDto::class.java),
        )

        val parsed = adapter.fromJson(json)

        assertThat(parsed?.data?.totalUnread).isEqualTo(2)
        assertThat(parsed?.data?.conversations).isEqualTo(1)
    }
}
