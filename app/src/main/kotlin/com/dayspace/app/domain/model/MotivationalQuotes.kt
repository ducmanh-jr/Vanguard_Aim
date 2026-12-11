package com.dayspace.app.domain.model

data class MotivationalQuote(
    val text: String,
    val author: String
)

object MotivationalQuotes {
    val quotes: List<MotivationalQuote> = listOf(
        MotivationalQuote("Quy tắc số 1: Không bao giờ để mất tiền. Quy tắc số 2: Không bao giờ quên quy tắc số 1.", "Warren Buffett"),
        MotivationalQuote("Giá cả là thứ bạn trả. Giá trị là thứ bạn nhận được.", "Warren Buffett"),
        MotivationalQuote("Hãy sợ hãi khi người khác tham lam, và hãy tham lam khi người khác sợ hãi.", "Warren Buffett"),
        MotivationalQuote("Khoản đầu tư tốt nhất bạn có thể thực hiện là đầu tư vào chính bản thân mình.", "Warren Buffett"),
        MotivationalQuote("Mất 20 năm để xây dựng danh tiếng, nhưng chỉ mất 5 phút để hủy hoại nó. Nếu bạn nghĩ về điều đó, bạn sẽ làm mọi thứ khác đi.", "Warren Buffett"),
        MotivationalQuote("Rủi ro đến từ việc bạn không biết mình đang làm gì.", "Warren Buffett"),
        MotivationalQuote("Ai đó đang ngồi dưới bóng mát hôm nay vì ai đó đã trồng một cái cây từ rất lâu rồi.", "Warren Buffett"),
        MotivationalQuote("Cơ hội không đến thường xuyên. Khi trời mưa vàng, hãy mang xô ra hứng chứ đừng mang cái đê.", "Warren Buffett"),
        MotivationalQuote("Bạn không cần phải làm những điều phi thường để có được kết quả phi thường.", "Warren Buffett"),
        MotivationalQuote("Sự khác biệt giữa người thành công và người thực sự thành công là người thực sự thành công nói 'Không' với hầu hết mọi thứ.", "Warren Buffett"),
        MotivationalQuote("Thị trường chứng khoán là công cụ chuyển tiền từ người thiếu kiên nhẫn sang người kiên nhẫn.", "Warren Buffett"),
        MotivationalQuote("Chỉ khi thủy triều rút xuống, bạn mới biết ai đang bơi mà không mặc đồ.", "Warren Buffett"),
        MotivationalQuote("Đừng tiết kiệm những gì còn lại sau khi chi tiêu, hãy chi tiêu những gì còn lại sau khi đã tiết kiệm.", "Warren Buffett"),
        MotivationalQuote("Thời gian là bạn của những doanh nghiệp tuyệt vời và là kẻ thù của những doanh nghiệp tầm thường.", "Warren Buffett"),
        MotivationalQuote("Hãy trung thực với bản thân, giữ kỷ luật mỗi ngày và để lãi kép làm phần việc còn lại.", "Warren Buffett"),
        MotivationalQuote("Mua một công ty tuyệt vời với mức giá hợp lý còn tốt hơn nhiều so với mua một công ty bình thường với mức giá rẻ.", "Warren Buffett"),
        MotivationalQuote("Bạn chỉ cần làm đúng rất ít điều trong đời miễn là bạn không làm quá nhiều điều sai lầm.", "Warren Buffett"),
        MotivationalQuote("Hãy vây quanh mình bởi những người giỏi hơn bạn. Bạn sẽ tự nhiên đi theo hướng của họ.", "Warren Buffett"),
        MotivationalQuote("Đọc 500 trang mỗi ngày. Kiến thức hoạt động giống như lãi kép vậy.", "Warren Buffett"),
        MotivationalQuote("Sự chân thành là món quà rất đắt giá. Đừng mong đợi nó từ những người rẻ tiền.", "Warren Buffett"),
        MotivationalQuote("Nếu bạn không tìm được cách kiếm tiền ngay cả khi đang ngủ, bạn sẽ phải làm việc cho đến hết đời.", "Warren Buffett"),
        MotivationalQuote("Thói quen giống như sợi xích: ban đầu quá nhẹ để cảm nhận, cho đến khi quá nặng để phá vỡ.", "Warren Buffett"),
        MotivationalQuote("Người khôn ngoan làm ngay từ đầu những gì kẻ dại dột làm ở phút cuối.", "Warren Buffett"),
        MotivationalQuote("Kiên nhẫn, kỷ luật và tư duy độc lập quan trọng hơn chỉ số IQ rất nhiều.", "Warren Buffett"),
        MotivationalQuote("Thước đo thành công thực sự là có bao nhiêu người bạn thực sự yêu thương bạn.", "Warren Buffett"),
        MotivationalQuote("Tất cả những gì tôi muốn biết là nơi tôi sẽ chết, để tôi không bao giờ đến đó.", "Charlie Munger"),
        MotivationalQuote("Hãy dành mỗi ngày để cố gắng thông minh hơn một chút so với lúc bạn thức dậy.", "Charlie Munger"),
        MotivationalQuote("Kỷ luật là cầu nối giữa mục tiêu và thành tựu.", "Jim Rohn"),
        MotivationalQuote("Đừng đếm từng ngày, hãy làm cho mỗi ngày đều đáng giá.", "Muhammad Ali"),
        MotivationalQuote("Thành công là tổng hòa của những nỗ lực nhỏ bé được lặp đi lặp lại ngày qua ngày.", "Robert Collier")
    )

    fun quoteForSlot(dayOfYear: Int, slotIndex: Int): MotivationalQuote {
        val index = ((dayOfYear * 3) + slotIndex).mod(quotes.size)
        return quotes[index]
    }
}

object Home3SamplePosts {
    val sampleMarkdownPost: String = """
        # Hướng dẫn ghi chú Markdown & ChatGPT trên Trang 3

        Trang chủ 3 hỗ trợ đầy đủ **Markdown**, **Code Block** và đọc **hội thoại ChatGPT** ngay tại chỗ.

        > Mẹo: Bạn có thể đính kèm file `.md` hoặc dán cuộc hội thoại ChatGPT vào bài đăng!

        ```kotlin
        // Ví dụ code block có nút Copy
        fun compoundInterest(principal: Double, rate: Double, years: Int): Double {
            return principal * Math.pow(1.0 + rate, years.toDouble())
        }
        ```

        ---
        You said: Làm sao để duy trì thói quen đọc sách mỗi ngày?
        ChatGPT said: Hãy bắt đầu với quy tắc 10 trang hoặc 15 phút cố định mỗi tối trước khi ngủ, đặt sách ngay cạnh gối và tắt thông báo điện thoại.
    """.trimIndent()
}
