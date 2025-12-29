const sessions = {};

module.exports = {
    getSession: function(userId) {
        if (!sessions[userId]) {
            sessions[userId] = {};
        }
        return sessions[userId];
    },

    setSession: function(userId, data) {
        sessions[userId] = { ...sessions[userId], ...data };
    },

    clearSession: function(userId) {
        delete sessions[userId];
    }
};
