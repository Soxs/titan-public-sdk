#pragma once

#include "actor.h"
#include "client.h"
#include "detail/mouse_preview_abi.h"
#include "plugin.h"
#include "render.h"
#include "world_point.h"

#include <algorithm>
#include <cstdint>
#include <string_view>

namespace titan {

/// Offer a copied target for the user to preview. The request never moves the
/// cursor, performs an action or follows a live target after submission.
class MousePreview final {
public:
    MousePreview() = delete;

    enum class Status : std::int32_t {
        Unavailable = 0, Pending = 1, Opened = 2, Dismissed = 3, Expired = 4, Canceled = 5
    };

    /// Game canvas pixels from the top left. Both dimensions must be positive.
    struct Rect {
        std::int32_t x = 0, y = 0, width = 0, height = 0;
    };

private:
    // Both APIs capture the same value snapshot but query separate services.
    friend class MouseAssist;
    friend class PassiveMouse;
    using Target = detail::mouse_preview::Target;
    using Service = detail::mouse_preview::ServiceV1;

    static const Service* service(const Plugin& owner) noexcept {
        const auto* host = owner.host();
        if (!host || !host->getHostService) return nullptr;
        const auto* api = static_cast<const Service*>(host->getHostService(detail::mouse_preview::kServiceId));
        return api && api->size >= sizeof(Service) && api->version == 1 &&
               api->submit && api->status && api->cancel ? api : nullptr;
    }

    template<class State>
    static Target scene(std::int32_t kind, std::int32_t id, const State& state) {
        return {kind, id, state.worldX, state.worldY, state.plane, state.worldViewId};
    }

    static Target encode(const Npc& npc) {
        if (!npc.exists()) return {};
        const auto& state = npc.raw();
        auto t = scene(1, state.npcId, state);
        t.slot = state.hashIndex;
        return t;
    }
    static Target encode(const Player& player) {
        if (!player.exists()) return {};
        const auto& state = player.raw();
        return scene(2, state.hashIndex, state);
    }
    static Target encode(const Actor& actor) {
        if (const auto* npc = actor.asNpc()) return encode(*npc);
        if (const auto* player = actor.asPlayer()) return encode(*player);
        return {};
    }
    static Target encode(const TileObject& object) {
        if (!object.exists()) return {};
        const auto& state = object.raw();
        auto t = scene(3, state.locId, state);
        t.width = (std::max)(1, state.sizeX);
        t.height = (std::max)(1, state.sizeY);
        return t;
    }
    static Target encode(const GroundItem& item) {
        if (!item.exists()) return {};
        const auto& state = item.raw();
        return scene(4, state.itemId, state);
    }
    static Target encode(const Item& item) {
        Target t{5, item.id()};
        t.slot = item.slot();
        return t;
    }
    static Target encode(const WidgetSnapshot& widget) {
        if (widget.hidden || widget.selfHidden || !widget.visible ||
            widget.width <= 0 || widget.height <= 0 ||
            widget.dynamicPath.size() > detail::mouse_preview::kMaxPath) return {};
        Target t{6, widget.packedId, widget.screenX, widget.screenY};
        t.width = widget.width;
        t.height = widget.height;
        t.itemId = widget.itemId;
        t.rootId = widget.rootPackedId;
        if (!widget.dynamicPath.empty()) {
            t.pathLength = static_cast<std::int32_t>(widget.dynamicPath.size());
            std::copy(widget.dynamicPath.begin(), widget.dynamicPath.end(), t.path);
        } else if (widget.dynamicChildSlot >= 0) {
            if (!t.rootId) t.rootId = widget.dynamicParentPackedId;
            t.pathLength = 1;
            t.path[0] = widget.dynamicChildSlot;
        } else if (!t.rootId) {
            t.rootId = widget.packedId;
        }
        return t;
    }
    static Target encode(const Widget& widget) {
        return widget.exists() ? encode(widget.snapshot()) : Target{};
    }
    static Target encode(const WorldPoint& point) {
        return {7, -1, point.x, point.y, point.z, point.worldViewId};
    }
    static Target encode(const ScreenPoint& point) {
        return {8, -1, point.x, point.y};
    }
    static Target encode(const Rect& rect) {
        Target t{9, -1, rect.x, rect.y};
        t.width = rect.width;
        t.height = rect.height;
        return t;
    }

public:
    /// Returns a positive ticket belonging to this plugin instance or zero
    /// when the target, request or host service is unavailable.
    template<class T>
        requires requires(const T& value) { encode(value); }
    static std::int32_t submit(const Plugin& owner, const T& target, std::string_view reason = {},
                               std::uint32_t durationMs = detail::mouse_preview::kDefaultDurationMs) noexcept {
        const auto* api = service(owner);
        if (!api) return 0;
        try {
            const auto value = encode(target);
            if (!detail::mouse_preview::validRequest(value, reason, durationMs)) return 0;
            const auto ticket = api->submit(&owner, owner.id(), &value, reason.data(),
                                            static_cast<std::uint32_t>(reason.size()), durationMs);
            return ticket > 0 ? ticket : 0;
        } catch (...) {
            return 0;
        }
    }

    static Status status(const Plugin& owner, std::int32_t ticket) noexcept {
        if (ticket <= 0) return Status::Unavailable;
        const auto* api = service(owner);
        if (!api) return Status::Unavailable;
        const auto value = api->status(&owner, owner.id(), ticket);
        return value >= 1 && value <= static_cast<std::int32_t>(Status::Canceled)
            ? static_cast<Status>(value) : Status::Unavailable;
    }

    static bool cancel(const Plugin& owner, std::int32_t ticket) noexcept {
        if (ticket <= 0) return false;
        const auto* api = service(owner);
        return api && api->cancel(&owner, owner.id(), ticket) != 0;
    }
};
} // namespace titan
