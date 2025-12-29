const dbs = require('../core/database');
const utils = require('../core/utils');

module.exports = function(bot) {
    bot.action('stats_panel', (ctx) => {
        dbs.files.find({}, (err, files) => {
            dbs.users.find({}, (err, users) => {
                const totalFiles = files.length;
                const totalDownloads = files.reduce((sum, f) => sum + (f.downloads || 0), 0);
                const totalSize = files.reduce((sum, f) => sum + (f.file_size || 0), 0);
                
                const activeUsers = users.filter(u => {
                    const lastSeen = u.last_seen || 0;
                    return Date.now() - lastSeen < 7 * 24 * 60 * 60 * 1000;
                }).length;
                
                const fileTypes = {};
                files.forEach(f => {
                    fileTypes[f.file_type] = (fileTypes[f.file_type] || 0) + 1;
                });
                
                let text = '📊 Statistics\n\n';
                text += `📁 Total Files: ${totalFiles}\n`;
                text += `📥 Total Downloads: ${totalDownloads}\n`;
                text += `💾 Total Size: ${utils.formatBytes(totalSize)}\n`;
                text += `👥 Total Users: ${users.length}\n`;
                text += `👤 Active Users (7d): ${activeUsers}\n\n`;
                text += 'File Types:\n';
                Object.entries(fileTypes).forEach(([type, count]) => {
                    text += `• ${type}: ${count}\n`;
                });
                
                ctx.editMessageText(text, {
                    reply_markup: {
                        inline_keyboard: [
                            [{ text: '📈 Daily Stats', callback_data: 'daily_stats' }],
                            [{ text: '🔙 Back', callback_data: 'back_to_panel' }]
                        ]
                    }
                });
            });
        });
    });
    
    bot.action('daily_stats', async (ctx) => {
        const files = await new Promise((resolve) => {
            dbs.files.find({}, (err, docs) => resolve(docs || []));
        });
        
        const dailyStats = {};
        files.forEach(file => {
            const date = new Date(file.created_at).toLocaleDateString('fa-IR');
            dailyStats[date] = (dailyStats[date] || 0) + 1;
        });
        
        let text = '📅 Daily Uploads (Last 7 days)\n\n';
        
        const dates = Object.keys(dailyStats).slice(-7);
        dates.forEach(date => {
            text += `${date}: ${dailyStats[date]} files\n`;
        });
        
        ctx.editMessageText(text, {
            reply_markup: {
                inline_keyboard: [
                    [{ text: '📊 Main Stats', callback_data: 'stats_panel' }],
                    [{ text: '🔙 Back', callback_data: 'back_to_panel' }]
                ]
            }
        });
    });
    
    bot.command('stats', (ctx) => {
        if (!utils.isAdmin(ctx.from.id)) return;
        
        dbs.files.count({}, (err, fileCount) => {
            dbs.files.find({}, (err, files) => {
                const totalDownloads = files.reduce((sum, file) => sum + (file.downloads || 0), 0);
                const totalSize = files.reduce((sum, file) => sum + (file.file_size || 0), 0);
                
                ctx.reply(`Bot Statistics:\n\nFiles: ${fileCount}\nDownloads: ${totalDownloads}\nTotal Size: ${utils.formatBytes(totalSize)}`);
            });
        });
    });
};
