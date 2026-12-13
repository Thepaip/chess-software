CREATE TABLE IF NOT EXISTS rooms (
                                     id VARCHAR(16) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    white_player VARCHAR(50),
    black_player VARCHAR(50),
    status VARCHAR(20) NOT NULL,
    current_turn VARCHAR(10) NOT NULL,
    winner VARCHAR(10),
    current_fen TEXT NOT NULL,
    created_at VARCHAR(40) NOT NULL
    );

CREATE TABLE IF NOT EXISTS moves (
                                     id SERIAL PRIMARY KEY,
                                     room_id VARCHAR(16) NOT NULL REFERENCES rooms(id) ON DELETE CASCADE,
    move_number INT NOT NULL,
    from_square VARCHAR(4) NOT NULL,
    to_square VARCHAR(4) NOT NULL,
    promotion VARCHAR(16),
    notation VARCHAR(20) NOT NULL,
    fen_after TEXT NOT NULL,
    played_at VARCHAR(40) NOT NULL
    );