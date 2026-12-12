package com.stockpulse.controller;

import com.stockpulse.model.Notification;
import com.stockpulse.service.NotificationService;
import com.stockpulse.service.ServiceException;
import com.stockpulse.util.JsonUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Servlet controller for listing and marking stock alert notifications.
 * Endpoint: /api/notifications
 */
@WebServlet("/api/notifications")
public class NotificationServlet extends HttpServlet {

    private NotificationService notificationService;

    @Override
    public void init() {
        this.notificationService = new NotificationService();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String filter = req.getParameter("filter");
            List<Notification> notifications;
            if ("unread".equalsIgnoreCase(filter)) {
                notifications = notificationService.getUnreadNotifications();
            } else {
                notifications = notificationService.getAllNotifications();
                if ("read".equalsIgnoreCase(filter)) {
                    notifications = notifications.stream()
                            .filter(Notification::isRead)
                            .toList();
                }
            }

            int unreadCount = notificationService.getUnreadCount();
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("notifications", notifications);
            data.put("unreadCount", unreadCount);

            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, null, data);
        } catch (SQLException e) {
            getServletContext().log("Database error in NotificationServlet.doGet", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to load notifications.");
        }
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            String action = req.getParameter("action");
            if ("markAllRead".equalsIgnoreCase(action)) {
                int updatedCount = notificationService.markAllAsRead();
                Map<String, Object> data = new LinkedHashMap<>();
                data.put("updatedCount", updatedCount);
                data.put("unreadCount", notificationService.getUnreadCount());
                JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, "All notifications marked as read.", data);
                return;
            }

            String idParam = req.getParameter("id");
            if (idParam == null || idParam.isBlank()) {
                throw new ServiceException(400, "Specify notification id or action=markAllRead.");
            }
            int id = parsePositiveInt(idParam, "Invalid notification ID.");
            notificationService.markAsRead(id);

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("unreadCount", notificationService.getUnreadCount());
            JsonUtil.writeSuccess(resp, HttpServletResponse.SC_OK, "Notification marked as read.", data);
        } catch (ServiceException e) {
            JsonUtil.writeError(resp, e.getStatusCode(), e.getMessage());
        } catch (SQLException e) {
            getServletContext().log("Database error in NotificationServlet.doPut", e);
            JsonUtil.writeError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to update notification status.");
        }
    }

    private int parsePositiveInt(String raw, String errorMessage) {
        try {
            int value = Integer.parseInt(raw.trim());
            if (value <= 0) {
                throw new ServiceException(400, errorMessage);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ServiceException(400, errorMessage);
        }
    }
}
