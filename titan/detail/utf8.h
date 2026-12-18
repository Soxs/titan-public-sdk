#pragma once

#include <cstddef>
#include <cstring>
#include <string_view>

namespace titan::detail {

/// How many bytes of @p text fit into @p limit without cutting a character in
/// half. Text that isn't UTF-8 is cut at the limit.
inline std::size_t utf8Fit(std::string_view text, std::size_t limit) noexcept {
    if (text.size() <= limit) return text.size();
    std::size_t end = limit;
    for (int i = 0; i < 4 && end > 0; ++i, --end)
        if ((static_cast<unsigned char>(text[end]) & 0xC0u) != 0x80u) return end;
    return limit;
}

/// The length of @p text without a character that was cut off at its end.
inline std::size_t utf8Whole(std::string_view text) noexcept {
    std::size_t tail = 0;
    while (tail < 3 && tail < text.size() &&
           (static_cast<unsigned char>(text[text.size() - 1 - tail]) & 0xC0u) == 0x80u) ++tail;
    if (tail >= text.size()) return text.size();
    const auto lead = static_cast<unsigned char>(text[text.size() - 1 - tail]);
    const std::size_t needed = lead >= 0xF0u ? 3 : lead >= 0xE0u ? 2 : lead >= 0xC0u ? 1 : 0;
    return tail < needed ? text.size() - 1 - tail : text.size();
}

inline void copyUtf8(char* dst, std::size_t capacity, std::string_view text) noexcept {
    if (!dst || !capacity) return;
    const std::size_t length = utf8Fit(text, capacity - 1);
    if (length) std::memcpy(dst, text.data(), length);
    dst[length] = '\0';
}

}  // namespace titan::detail
