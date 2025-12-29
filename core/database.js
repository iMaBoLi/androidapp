const Datastore = require('nedb');
const config = require('../config');
const fs = require('fs');

if (!fs.existsSync(config.DATA_DIR)) {
    fs.mkdirSync(config.DATA_DIR);
}

const dbs = {
    files: new Datastore({ filename: `${config.DATA_DIR}/files.db`, autoload: true }),
    ads: new Datastore({ filename: `${config.DATA_DIR}/ads.db`, autoload: true }),
    channels: new Datastore({ filename: `${config.DATA_DIR}/channels.db`, autoload: true }),
    users: new Datastore({ filename: `${config.DATA_DIR}/users.db`, autoload: true }),
    settings: new Datastore({ filename: `${config.DATA_DIR}/settings.db`, autoload: true })
};

module.exports = dbs;
