const IS_LOCAL_DEV = window.location.protocol === "file:" || window.location.port === "63342";
const API_BASE = IS_LOCAL_DEV ? "http://localhost:8080" : "";
const WS_BASE = IS_LOCAL_DEV
    ? "ws://localhost:8080"
    : `${window.location.protocol === "https:" ? "wss:" : "ws:"}//${window.location.host}`;

const PIECE_UNICODE = {
    P: "♙", R: "♖", N: "♘", B: "♗", Q: "♕", K: "♔",
    p: "♟", r: "♜", n: "♞", b: "♝", q: "♛", k: "♚"
};
const INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w - - 0 1";

let currentRoom = null;
let selectedSquare = null;
let replayIndex = null;
let socket = null;

const boardEl = document.getElementById("chessBoard");
const toastEl = document.getElementById("toast");

function notify(msg) { toastEl.textContent = msg; }

function fenToGrid(fen) {
    const rows = fen.split(" ")[0].split("/");
    return rows.map(row => {
        const line = [];
        for (const ch of row) {
            if (/\d/.test(ch)) {
                for (let i = 0; i < Number(ch); i++) line.push(null);
            } else {
                line.push(ch);
            }
        }
        return line;
    });
}

function buildReplayFen(moves, upToIndex) {
    const grid = fenToGrid(INITIAL_FEN);
    for (let i = 0; i <= upToIndex && i < moves.length; i++) {
        const m = moves[i];
        const fc = m.from.charCodeAt(0) - 97, fr = 8 - Number(m.from[1]);
        const tc = m.to.charCodeAt(0) - 97, tr = 8 - Number(m.to[1]);
        grid[tr][tc] = grid[fr][fc];
        grid[fr][fc] = null;
    }
    return grid.map(r => r.map(c => c || "1").join("")).join("/");
}

function renderBoard() {
    const fen = (currentRoom && replayIndex !== null)
        ? buildReplayFen(currentRoom.moves, replayIndex)
        : (currentRoom ? currentRoom.fen : INITIAL_FEN);
    const grid = fenToGrid(fen);

    boardEl.innerHTML = "";
    for (let r = 0; r < 8; r++) {
        for (let c = 0; c < 8; c++) {
            const sqName = String.fromCharCode(97 + c) + (8 - r);
            const sq = document.createElement("div");
            sq.className = `square ${(r + c) % 2 === 0 ? "light" : "dark"} ${selectedSquare === sqName ? "selected" : ""}`;
            sq.innerHTML = `<span class="coord">${sqName}</span>${grid[r][c] ? PIECE_UNICODE[grid[r][c]] : ""}`;
            sq.onclick = () => onSquareClick(sqName);
            boardEl.appendChild(sq);
        }
    }
}

async function onSquareClick(square) {
    if (!currentRoom) return notify("Primero crea o únete a una sala.");
    if (replayIndex !== null) return notify("Pulsa 'Vivo' para salir del modo repetición.");

    if (!selectedSquare) {
        selectedSquare = square;
        renderBoard();
        return;
    }
    if (selectedSquare === square) {
        selectedSquare = null;
        renderBoard();
        return;
    }
    const from = selectedSquare;
    selectedSquare = null;
    renderBoard();

    const playerName = document.getElementById("playerName").value.trim();
    try {
        const res = await fetch(`${API_BASE}/api/rooms/${currentRoom.roomId}/moves`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ playerName, from, to: square, promotion: "Q" })
        });
        const node = res.headers.get("X-Node");
        if (node) document.getElementById("nodeBadge").textContent = `Nodo activo: ${node}`;
        const data = await res.json();
        if (!res.ok) throw new Error(data.error || "Jugada inválida");
        updateRoomUI(data);
        notify(`Jugada realizada: ${from}-${square}`);
    } catch (err) {
        notify(err.message);
    }
}

function updateRoomUI(room) {
    currentRoom = room;
    document.getElementById("whitePlayerLabel").textContent = `♔ Blancas: ${room.whitePlayer || "Esperando..."}`;
    document.getElementById("blackPlayerLabel").textContent = `♚ Negras: ${room.blackPlayer || "Esperando..."}`;
    document.getElementById("turnPill").textContent = `${room.status} | Turno: ${room.currentTurn}`;
    document.getElementById("roomCodePill").textContent = `Sala: ${room.roomId}`;

    const movesList = document.getElementById("movesList");
    movesList.innerHTML = "";
    room.moves.forEach((m, idx) => {
        const li = document.createElement("li");
        li.textContent = `${m.notation}`;
        if (replayIndex === idx) li.classList.add("active");
        li.onclick = () => { replayIndex = idx; updateRoomUI(currentRoom); };
        movesList.appendChild(li);
    });
    renderBoard();
}

function connectWs(roomId) {
    if (socket) socket.close();
    socket = new WebSocket(`${WS_BASE}/ws/rooms/${roomId}`);
    socket.onmessage = (ev) => {
        const msg = JSON.parse(ev.data);
        if (msg.type === "ROOM_UPDATED") {
            replayIndex = null;
            updateRoomUI(msg.payload);
        } else if (msg.type === "CHAT_MESSAGE") {
            const box = document.getElementById("chatMessages");
            const p = document.createElement("div");
            p.innerHTML = `<strong>${msg.payload.sender}:</strong> ${msg.payload.message}`;
            box.appendChild(p);
            box.scrollTop = box.scrollHeight;
        }
    };
}

document.getElementById("createRoomBtn").onclick = async () => {
    const creatorName = document.getElementById("playerName").value.trim();
    const roomName = document.getElementById("roomName").value.trim();
    const preferredColor = document.getElementById("preferredColor").value;
    try {
        const res = await fetch(`${API_BASE}/api/rooms`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ roomName, creatorName, preferredColor })
        });
        const node = res.headers.get("X-Node");
        if (node) document.getElementById("nodeBadge").textContent = `Nodo activo: ${node}`;
        const data = await res.json();
        if (!res.ok) throw new Error(data.error);
        updateRoomUI(data.room);
        connectWs(data.room.roomId);
        loadRooms();
        notify(`Sala ${data.room.roomId} creada. Comparte el código con tu rival.`);
    } catch (err) { notify(err.message); }
};

document.getElementById("joinRoomBtn").onclick = async () => {
    const playerName = document.getElementById("playerName").value.trim();
    const code = document.getElementById("joinCodeInput").value.trim().toUpperCase();
    try {
        const res = await fetch(`${API_BASE}/api/rooms/${code}/join`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify({ playerName })
        });
        const data = await res.json();
        if (!res.ok) throw new Error(data.error);
        updateRoomUI(data.room);
        connectWs(data.room.roomId);
        notify(`Unido a sala ${code} como ${data.assignedColor}`);
    } catch (err) { notify(err.message); }
};

document.getElementById("exportBtn").onclick = () => {
    if (!currentRoom) return notify("Crea o únete a una sala para exportar su resumen.");
    window.open(`${API_BASE}/api/rooms/${currentRoom.roomId}/export`, "_blank");
};

document.getElementById("chatForm").onsubmit = async (e) => {
    e.preventDefault();
    if (!currentRoom) return;
    const sender = document.getElementById("playerName").value.trim() || "Invitado";
    const input = document.getElementById("chatInput");
    const message = input.value.trim();
    if (!message) return;
    input.value = "";
    await fetch(`${API_BASE}/api/rooms/${currentRoom.roomId}/chat`, {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ sender, message })
    });
};

document.getElementById("prevMoveBtn").onclick = () => {
    if (!currentRoom || currentRoom.moves.length === 0) return;
    replayIndex = replayIndex === null ? currentRoom.moves.length - 2 : Math.max(-1, replayIndex - 1);
    updateRoomUI(currentRoom);
};
document.getElementById("nextMoveBtn").onclick = () => {
    if (!currentRoom || replayIndex === null) return;
    replayIndex = replayIndex + 1 >= currentRoom.moves.length ? null : replayIndex + 1;
    updateRoomUI(currentRoom);
};
document.getElementById("liveBtn").onclick = () => { replayIndex = null; if (currentRoom) updateRoomUI(currentRoom); };

async function loadRooms() {
    try {
        const res = await fetch(`${API_BASE}/api/rooms`);
        const node = res.headers.get("X-Node");
        if (node) document.getElementById("nodeBadge").textContent = `Nodo activo: ${node}`;
        const rooms = await res.json();
        const ul = document.getElementById("roomsList");
        ul.innerHTML = "";
        rooms.forEach(r => {
            const li = document.createElement("li");
            li.innerHTML = `<span><strong>${r.roomId}</strong> (${r.status})</span>`;
            const btn = document.createElement("button");
            btn.className = "btn small";
            btn.textContent = "Entrar";
            btn.onclick = () => { document.getElementById("joinCodeInput").value = r.roomId; document.getElementById("joinRoomBtn").click(); };
            li.appendChild(btn);
            ul.appendChild(li);
        });
    } catch (_) {}
}

document.getElementById("refreshRoomsBtn").onclick = loadRooms;
renderBoard();
loadRooms();