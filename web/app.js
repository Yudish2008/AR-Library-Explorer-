import * as THREE from "three";

// ============================================================================
// Constants & Catalog Metadata (1 unit = 1 cm, +Y up)
// ============================================================================
const ROOM_WIDTH = 1400;
const ROOM_DEPTH = 1600;
const WALL_HEIGHT = 420;
const HALF_W = ROOM_WIDTH / 2;
const HALF_D = ROOM_DEPTH / 2;

const BOOK_PALETTE = [
    0x8a2a28, 0x264872, 0x2a5e3e, 0xa26e2c, 0x5c3628,
    0x683460, 0x3a5c62, 0x9a4830, 0x42444c, 0xb8924e
];

const CATEGORIES = [
    "Literature", "Physics", "Astronomy", "History",
    "Architecture", "Mathematics", "Natural Science", "Philosophy"
];

const FEATURED_TITLES = [
    "The Architecture of Quiet Light",
    "Celestial Cartography & Star Lore",
    "Principia of Motion and Form",
    "Chronicles of the Grand Reading Hall",
    "Foundations of Pure Geometry",
    "Botanical Atlases of the Old World",
    "Essays on Curiosity and Reason",
    "Voyages Across Meridian Seas",
    "Harmony of Timber and Stone",
    "Letters to a Young Naturalist"
];

const AUTHORS = [
    "Dr. Clara Vance", "Arthur Pendelton", "Prof. Julian Thorne",
    "Eleanor Ashford", "Marcus Halstead", "Dr. Helena Rook",
    "Samuel Whitmore", "Beatrice Sterling", "Prof. Owen Mercer", "Linnea Lindqvist"
];

const STORAGE_KEY = "ar_library_explorer_web_v1";

// ============================================================================
// Procedural Textures
// ============================================================================
function createParquetTexture() {
    const c = document.createElement("canvas");
    c.width = 256;
    c.height = 256;
    const g = c.getContext("2d");
    g.fillStyle = "#96683c";
    g.fillRect(0, 0, 256, 256);
    const pw = 64, ph = 32;
    for (let row = 0; row < 8; row++) {
        const offset = (row % 2) * (pw / 2);
        for (let col = -1; col < 5; col++) {
            const x = col * pw + offset;
            const y = row * ph;
            const shade = ((row * 7 + col * 13) & 3) * 8;
            g.fillStyle = `rgb(${148 + shade}, ${102 + shade}, ${58 + Math.floor(shade * 0.6)})`;
            g.fillRect(x + 1, y + 1, pw - 2, ph - 2);
        }
    }
    const tex = new THREE.CanvasTexture(c);
    tex.wrapS = tex.wrapT = THREE.RepeatWrapping;
    tex.repeat.set(7, 8);
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
}

function createRugTexture() {
    const c = document.createElement("canvas");
    c.width = 256;
    c.height = 256;
    const g = c.getContext("2d");
    g.fillStyle = "#22304c";
    g.fillRect(0, 0, 256, 256);
    g.strokeStyle = "#c6a25c";
    g.lineWidth = 8;
    g.strokeRect(14, 14, 228, 228);
    g.fillStyle = "#7a262a";
    g.fillRect(24, 24, 208, 208);
    g.strokeRect(36, 36, 184, 184);
    const tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
}

function createPaperEdgeTexture() {
    const c = document.createElement("canvas");
    c.width = 32;
    c.height = 64;
    const g = c.getContext("2d");
    for (let y = 0; y < 64; y++) {
        g.fillStyle = y % 3 === 0 ? "#cfc4ae" : "#f2ebda";
        g.fillRect(0, y, 32, 1);
    }
    const tex = new THREE.CanvasTexture(c);
    tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
}

// ============================================================================
// Page Content Renderer & Texture Cache
// ============================================================================
class PageContentRenderer {
    constructor() {
        this.nightMode = false;
        this.fontScale = 1.0;
        this.cache = new Map();
    }

    clearCache() {
        for (const tex of this.cache.values()) tex.dispose();
        this.cache.clear();
    }

    getChapters(book) {
        const total = Math.max(4, book.pageCount);
        const titles = {
            Physics: ["Laws of Curvature", "Equilibrium & Tension", "Optics of Parchment"],
            Astronomy: ["Meridian Skies", "Planetary Orbits", "Star Catalogs"],
            Architecture: ["Timber & Stone", "Vaults of Quiet Light", "The Reading Hall"],
            Mathematics: ["Curves & Tangents", "Arc Length Proofs", "Harmonic Proportions"]
        }[book.category] || ["Opening Reflections", "In the Quiet Hall", "Collected Observations"];

        const step = Math.max(4, Math.floor(total / titles.length));
        const chapters = [];
        for (let i = 0, p = 1; i < titles.length && p <= total; i++, p += step) {
            chapters.push({ chapterNumber: i + 1, title: titles[i], startPage: p });
        }
        return chapters;
    }

    renderPageTexture(book, pageNumber, leftSide, bookmarked) {
        const key = `${book.id}#${pageNumber}#${leftSide}#${this.nightMode}#${this.fontScale.toFixed(2)}#${bookmarked}`;
        if (this.cache.has(key)) {
            const existing = this.cache.get(key);
            this.cache.delete(key);
            this.cache.set(key, existing);
            return existing;
        }

        const w = 512, h = 720;
        const canvas = document.createElement("canvas");
        canvas.width = w;
        canvas.height = h;
        const g = canvas.getContext("2d");

        const paper = this.nightMode ? "#20242e" : "#faf5e8";
        const gutter = this.nightMode ? "#14171f" : "#dcd3be";
        const ink = this.nightMode ? "#e4e0d4" : "#2a2622";
        const muted = this.nightMode ? "#a0a6b2" : "#70665a";
        const accent = this.nightMode ? "#e0b868" : "#86342a";

        g.fillStyle = paper;
        g.fillRect(0, 0, w, h);

        const grad = g.createLinearGradient(leftSide ? w - 34 : 0, 0, leftSide ? w : 34, 0);
        grad.addColorStop(0, leftSide ? paper : gutter);
        grad.addColorStop(1, leftSide ? gutter : paper);
        g.fillStyle = grad;
        g.fillRect(leftSide ? w - 34 : 0, 0, 34, h);

        g.strokeStyle = this.nightMode ? "rgba(160,166,178,0.28)" : "rgba(112,102,90,0.28)";
        g.lineWidth = 1.2;
        g.strokeRect(24, 24, w - 48, h - 48);

        if (bookmarked && pageNumber > 0) {
            const rx = leftSide ? 44 : w - 66;
            g.fillStyle = "#c63430";
            g.beginPath();
            g.moveTo(rx, 24);
            g.lineTo(rx + 22, 24);
            g.lineTo(rx + 22, 72);
            g.lineTo(rx + 11, 58);
            g.lineTo(rx, 72);
            g.closePath();
            g.fill();
        }

        const marginLeft = leftSide ? 42 : 48;
        const contentW = w - 90;

        g.fillStyle = muted;
        g.font = "italic 13px Georgia, serif";
        g.textAlign = leftSide ? "left" : "right";
        g.fillText(book.title, leftSide ? marginLeft : w - 42, 50);

        const chapters = this.getChapters(book);
        let activeChapter = chapters[0];
        let heading = null;
        if (pageNumber <= 0) heading = book.title;
        else if (pageNumber > book.pageCount) heading = "End of Volume";
        else {
            for (const ch of chapters) {
                if (ch.startPage === pageNumber) heading = `Chapter ${ch.chapterNumber} — ${ch.title}`;
                if (ch.startPage <= pageNumber) activeChapter = ch;
            }
        }

        let cursorY = 92;
        if (heading) {
            g.fillStyle = accent;
            g.font = `bold ${Math.round(18 * this.fontScale)}px Georgia, serif`;
            g.textAlign = "left";
            g.fillText(heading, marginLeft, cursorY, contentW);
            cursorY += 12;
            g.strokeStyle = accent;
            g.beginPath();
            g.moveTo(marginLeft, cursorY);
            g.lineTo(marginLeft + contentW * 0.65, cursorY);
            g.stroke();
            cursorY += 28;
        }

        if ((pageNumber <= 0 || pageNumber % 4 === 2) && pageNumber <= book.pageCount) {
            g.strokeStyle = muted;
            g.strokeRect(marginLeft, cursorY, contentW, 140);
            const cx = marginLeft + contentW / 2;
            const cy = cursorY + 64;
            g.strokeStyle = accent;
            g.beginPath();
            g.arc(cx, cy, 44, 0, Math.PI * 2);
            g.stroke();
            g.beginPath();
            g.arc(cx, cy, 26, 0, Math.PI * 2);
            g.stroke();
            const ang = Math.max(0, pageNumber) * 0.55;
            g.fillStyle = accent;
            g.beginPath();
            g.arc(cx + Math.cos(ang) * 44, cy + Math.sin(ang) * 44, 4.5, 0, Math.PI * 2);
            g.fill();
            g.fillStyle = muted;
            g.font = "italic 11px Georgia, serif";
            g.textAlign = "center";
            g.fillText(`Fig. ${Math.max(1, pageNumber)} — Plate from ${book.category}`, cx, cursorY + 130);
            cursorY += 162;
        }

        const body = pageNumber <= 0
            ? `${book.description}\n\nAuthor: ${book.author}\nCategory: ${book.category}\nTotal Pages: ${book.pageCount}\n\nGrab and drag the right page corner to curl and turn pages in 3D.`
            : pageNumber > book.pageCount
                ? `You have reached the final leaf of "${book.title}" by ${book.author}.`
                : `In ${activeChapter.title}, ${book.author} explores ${book.category.toLowerCase()} (Section ${pageNumber}). Walking beneath the tall oak beams of the reading hall, every volume preserves centuries of careful observation.\n\nNotice how natural paper responds along the center spine: lifting one corner introduces gentle tension across the sheet, curving around the binding before settling softly onto the opposite side.\n\nUse bookmarks to mark key passages or swipe backward at any time to revisit earlier plates.`;

        g.fillStyle = ink;
        const fontSize = Math.round(14.2 * this.fontScale);
        g.font = `${fontSize}px Georgia, serif`;
        g.textAlign = "left";
        const lineH = fontSize * 1.48;

        for (const para of body.split("\n")) {
            const words = para.trim().split(/\s+/).filter(Boolean);
            let line = "";
            for (const word of words) {
                const test = line ? `${line} ${word}` : word;
                if (g.measureText(test).width > contentW && line) {
                    g.fillText(line, marginLeft, cursorY);
                    cursorY += lineH;
                    line = word;
                    if (cursorY > h - 68) break;
                } else {
                    line = test;
                }
            }
            if (line && cursorY <= h - 68) {
                g.fillText(line, marginLeft, cursorY);
                cursorY += lineH;
            }
            cursorY += lineH * 0.42;
            if (cursorY > h - 68) break;
        }

        g.fillStyle = muted;
        g.font = "bold 14px Georgia, serif";
        g.textAlign = "center";
        g.fillText(pageNumber <= 0 ? "TITLE LEAF" : `— ${pageNumber} —`, w / 2, h - 36);

        const tex = new THREE.CanvasTexture(canvas);
        tex.colorSpace = THREE.SRGBColorSpace;

        if (this.cache.size >= 24) {
            const oldestKey = this.cache.keys().next().value;
            this.cache.get(oldestKey).dispose();
            this.cache.delete(oldestKey);
        }
        this.cache.set(key, tex);
        return tex;
    }
}

// ============================================================================
// Custom 3D Page-Curl Mesh, Deformer & Spring-Damper Physics
// ============================================================================
class TurningPage3D {
    constructor(width, height, cols = 28, rows = 20) {
        this.width = width;
        this.height = height;
        this.cols = cols;
        this.rows = rows;
        this.thickness = 0.055;

        this.frontGeo = this.createGridGeometry(false);
        this.backGeo = this.createGridGeometry(true);

        this.frontMat = new THREE.MeshStandardMaterial({ color: 0xfaf5ea, roughness: 0.85, side: THREE.FrontSide });
        this.backMat = new THREE.MeshStandardMaterial({ color: 0xfaf5ea, roughness: 0.85, side: THREE.FrontSide });

        this.frontMesh = new THREE.Mesh(this.frontGeo, this.frontMat);
        this.backMesh = new THREE.Mesh(this.backGeo, this.backMat);
        this.group = new THREE.Group();
        this.group.add(this.frontMesh, this.backMesh);
        this.group.visible = false;

        this.state = "IDLE";
        this.progress = 0;
        this.targetProgress = 0;
        this.velocity = 0;
        this.cornerBias = 0.7;
        this.lift = 0;
        this.targetLift = 0;
        this.curlIntensity = 1.0;
        this.elasticWave = 0;
        this.elasticVel = 0;
        this.dragging = false;
        this.forwardTurn = true;
        this.willCommit = false;
        this.onComplete = null;
    }

    createGridGeometry(isBack) {
        const geo = new THREE.BufferGeometry();
        const vCount = (this.cols + 1) * (this.rows + 1);
        const positions = new Float32Array(vCount * 3);
        const normals = new Float32Array(vCount * 3);
        const uvs = new Float32Array(vCount * 2);
        const indices = [];

        let p = 0, t = 0;
        for (let r = 0; r <= this.rows; r++) {
            const v = r / this.rows;
            const z = (v - 0.5) * this.height; // v=0 top (-Z), v=1 bottom (+Z)
            for (let c = 0; c <= this.cols; c++) {
                const u = c / this.cols;
                positions[p] = u * this.width;
                positions[p + 1] = isBack ? -this.thickness : 0;
                positions[p + 2] = z;
                normals[p + 1] = isBack ? -1 : 1;
                p += 3;

                uvs[t] = isBack ? (1 - u) : u;
                uvs[t + 1] = 1 - v;
                t += 2;
            }
        }

        const stride = this.cols + 1;
        for (let r = 0; r < this.rows; r++) {
            for (let c = 0; c < this.cols; c++) {
                const tl = r * stride + c;
                const tr = tl + 1;
                const bl = tl + stride;
                const br = bl + 1;
                if (!isBack) {
                    indices.push(tl, bl, tr, tr, bl, br);
                } else {
                    indices.push(tl, tr, bl, tr, br, bl);
                }
            }
        }

        geo.setAttribute("position", new THREE.BufferAttribute(positions, 3));
        geo.setAttribute("normal", new THREE.BufferAttribute(normals, 3));
        geo.setAttribute("uv", new THREE.BufferAttribute(uvs, 2));
        geo.setIndex(indices);
        return geo;
    }

    setTextures(frontTex, backTex) {
        this.frontMat.map = frontTex;
        this.frontMat.needsUpdate = true;
        this.backMat.map = backTex;
        this.backMat.needsUpdate = true;
    }

    isBusy() {
        return this.state !== "IDLE";
    }

    beginGrab(forward, cornerBias) {
        if (this.isBusy()) return false;
        this.forwardTurn = forward;
        this.willCommit = false;
        this.state = "GRABBING";
        this.progress = forward ? 0 : 1;
        this.targetProgress = this.progress;
        this.velocity = 0;
        this.cornerBias = Math.max(-1, Math.min(1, cornerBias));
        this.lift = 0;
        this.targetLift = 0.85;
        this.curlIntensity = 1.05;
        this.elasticWave = 0;
        this.elasticVel = 0;
        this.dragging = true;
        this.deform();
        this.group.visible = true;
        return true;
    }

    dragTo(pull, cornerBias) {
        if (!this.dragging) return;
        const p = Math.max(0.02, Math.min(1, pull));
        this.targetProgress = this.forwardTurn ? p : 1 - p;
        this.cornerBias = Math.max(-1, Math.min(1, cornerBias));
        this.targetLift = 0.35 + 0.65 * Math.sin(Math.PI * this.targetProgress);
        this.curlIntensity = 0.9 + 0.35 * Math.sin(Math.PI * this.targetProgress);
        this.state = p < 0.08 ? "LIFTING" : p < 0.28 ? "BENDING" : "CURLING";
    }

    releaseGrab() {
        if (!this.dragging) return;
        this.dragging = false;
        this.targetLift = 0;
        const commitToLeft = this.forwardTurn
            ? (this.progress + this.velocity * 0.12) >= 0.34
            : (this.progress + this.velocity * 0.12) > 0.66;
        this.targetProgress = commitToLeft ? 1 : 0;
        this.willCommit = (this.forwardTurn && commitToLeft) || (!this.forwardTurn && !commitToLeft);
        this.state = "ROTATING";
    }

    triggerAnimatedTurn(forward, cornerBias = 0.75) {
        if (this.isBusy()) return false;
        this.forwardTurn = forward;
        this.willCommit = true;
        this.state = "ROTATING";
        this.progress = forward ? 0 : 1;
        this.targetProgress = forward ? 1 : 0;
        this.velocity = forward ? 1.7 : -1.7;
        this.cornerBias = cornerBias;
        this.lift = 0.75;
        this.targetLift = 0;
        this.curlIntensity = 1.15;
        this.elasticWave = 0;
        this.elasticVel = 0;
        this.dragging = false;
        this.deform();
        this.group.visible = true;
        return true;
    }

    update(dt) {
        if (this.state === "IDLE") return;
        const step = Math.min(0.033, Math.max(0.001, dt));

        if (this.dragging) {
            const prev = this.progress;
            this.progress += (this.targetProgress - this.progress) * Math.min(1, step * 22);
            this.velocity = (this.progress - prev) / step;
            this.lift += (this.targetLift - this.lift) * Math.min(1, step * 14);
            this.deform();
            return;
        }

        const stiffness = 24.0;
        const damping = 8.4;
        const gravity = this.progress < 0.5 ? -1.8 : 1.8;
        const err = this.targetProgress - this.progress;
        const accel = err * stiffness - this.velocity * damping + gravity * (1 - Math.abs(err));

        this.velocity += accel * step;
        const prev = this.progress;
        this.progress += this.velocity * step;

        if ((prev < 0.995 && this.progress >= 0.995) || (prev > 0.005 && this.progress <= 0.005)) {
            this.elasticVel = -Math.sign(this.velocity) * 2.4;
        }

        if (this.progress >= 1) {
            this.progress = 1;
            if (this.velocity > 0) this.velocity = 0;
        } else if (this.progress <= 0) {
            this.progress = 0;
            if (this.velocity < 0) this.velocity = 0;
        }

        this.lift = Math.max(0, this.lift - step * 2.4);
        const waveSpring = -58 * this.elasticWave - 9.5 * this.elasticVel;
        this.elasticVel += waveSpring * step;
        this.elasticWave += this.elasticVel * step;

        this.deform();

        if (this.state === "ROTATING" && Math.abs(this.targetProgress - this.progress) < 0.08) {
            this.state = "SETTLING";
        }
        if (Math.abs(this.targetProgress - this.progress) < 0.003 &&
            Math.abs(this.velocity) < 0.02 &&
            Math.abs(this.elasticWave) < 0.015) {
            this.group.visible = false;
            this.state = "IDLE";
            if (this.onComplete) this.onComplete(this.willCommit, this.forwardTurn);
        }
    }

    deform() {
        const fPos = this.frontGeo.attributes.position.array;
        const bPos = this.backGeo.attributes.position.array;
        const fNorm = this.frontGeo.attributes.normal.array;
        const bNorm = this.backGeo.attributes.normal.array;

        const ds = this.width / this.cols;
        const stride = this.cols + 1;
        const p = Math.max(0, Math.min(1, this.progress));

        for (let r = 0; r <= this.rows; r++) {
            const v = r / this.rows;
            const rowSigned = 0.5 - v; // +0.5 top (-Z), -0.5 bottom (+Z)
            const zBase = -rowSigned * this.height;

            const cornerOffset = this.cornerBias * rowSigned * 0.24 * Math.sin(Math.PI * p + 0.25);
            const localP = Math.max(0, Math.min(1, p + cornerOffset));
            const smoothP = localP * localP * (3 - 2 * localP);
            const spineAngle = Math.PI * smoothP; // +Y up: 0 (right) -> +PI/2 (up) -> +PI (left)
            const midSin = Math.sin(Math.PI * localP);

            const curlAmp = (1.15 * midSin * this.curlIntensity) + (0.35 * this.lift * (1 - localP));
            let cx = 0, cy = 0;

            for (let c = 0; c <= this.cols; c++) {
                const u = c / this.cols;
                const flex = u * u * (1.6 - 0.6 * u);
                const curlAngle = -curlAmp * flex * 1.55;
                const settleBend = -this.elasticWave * (u * u) * 0.28;
                const gutterArch = 0.10 * Math.cos(u * Math.PI) * Math.cos(spineAngle) * (1 - midSin);
                const grabLift = this.lift * Math.max(0, 0.5 + this.cornerBias * rowSigned) * u * 0.24;

                const theta = spineAngle + curlAngle + settleBend + gutterArch + grabLift;
                if (c > 0) {
                    cx += Math.cos(theta) * ds;
                    cy += Math.sin(theta) * ds;
                }

                const coneZ = this.cornerBias * rowSigned * midSin * u * 0.85;
                const z = zBase + coneZ;

                const nx = -Math.sin(theta);
                const ny = Math.cos(theta);

                const idx = (r * stride + c) * 3;
                fPos[idx] = cx;
                fPos[idx + 1] = cy;
                fPos[idx + 2] = z;

                bPos[idx] = cx - nx * this.thickness;
                bPos[idx + 1] = cy - ny * this.thickness;
                bPos[idx + 2] = z;

                fNorm[idx] = nx;
                fNorm[idx + 1] = ny;
                fNorm[idx + 2] = 0;

                bNorm[idx] = -nx;
                bNorm[idx + 1] = -ny;
                bNorm[idx + 2] = 0;
            }
        }

        this.frontGeo.attributes.position.needsUpdate = true;
        this.backGeo.attributes.position.needsUpdate = true;
        this.frontGeo.attributes.normal.needsUpdate = true;
        this.backGeo.attributes.normal.needsUpdate = true;
    }
}

// ============================================================================
// 3D Hardcover Book Model
// ============================================================================
class Book3DModel {
    constructor(book) {
        this.book = book;
        this.pageW = 17.5;
        this.pageH = 24.5;
        this.coverW = this.pageW + 1.0;
        this.coverH = this.pageH + 2.0;
        this.coverThick = 0.45;
        this.maxStack = 1.45;
        this.openProgress = 0;
        this.targetOpen = 0;

        this.group = new THREE.Group();
        const coverMat = new THREE.MeshStandardMaterial({ color: book.color, roughness: 0.55 });
        const spineMat = new THREE.MeshStandardMaterial({ color: new THREE.Color(book.color).multiplyScalar(0.8), roughness: 0.6 });
        const edgeMat = new THREE.MeshStandardMaterial({ map: createPaperEdgeTexture(), roughness: 0.85 });

        const spine = new THREE.Mesh(new THREE.BoxGeometry(2.6, this.coverThick + 0.3, this.coverH), spineMat);
        spine.position.y = (this.coverThick + 0.3) / 2;
        this.group.add(spine);

        this.backCover = new THREE.Group();
        const backBoard = new THREE.Mesh(new THREE.BoxGeometry(this.coverW, this.coverThick, this.coverH), coverMat);
        backBoard.position.set(this.coverW / 2, this.coverThick / 2, 0);
        this.backCover.position.x = 0.65;
        this.backCover.add(backBoard);
        this.group.add(this.backCover);

        this.frontCover = new THREE.Group();
        const frontBoard = new THREE.Mesh(new THREE.BoxGeometry(this.coverW, this.coverThick, this.coverH), coverMat);
        frontBoard.position.set(this.coverW / 2, this.coverThick / 2, 0);
        this.frontCover.position.x = 0.65;
        this.frontCover.add(frontBoard);
        this.group.add(this.frontCover);

        this.leftStack = new THREE.Mesh(new THREE.BoxGeometry(this.pageW, this.maxStack, this.pageH), edgeMat);
        this.leftStack.position.set(-0.65 - this.pageW / 2, this.coverThick + this.maxStack / 2, 0);
        this.leftPageMat = new THREE.MeshStandardMaterial({ color: 0xfaf5ea, roughness: 0.85 });
        this.leftSurface = new THREE.Mesh(new THREE.PlaneGeometry(this.pageW, this.pageH), this.leftPageMat);
        this.leftSurface.rotation.x = -Math.PI / 2;
        this.leftSurface.position.set(-0.65 - this.pageW / 2, this.coverThick + this.maxStack + 0.04, 0);
        this.leftGroup = new THREE.Group();
        this.leftGroup.add(this.leftStack, this.leftSurface);
        this.group.add(this.leftGroup);

        this.rightStack = new THREE.Mesh(new THREE.BoxGeometry(this.pageW, this.maxStack, this.pageH), edgeMat);
        this.rightStack.position.set(0.65 + this.pageW / 2, this.coverThick + this.maxStack / 2, 0);
        this.rightPageMat = new THREE.MeshStandardMaterial({ color: 0xfaf5ea, roughness: 0.85 });
        this.rightSurface = new THREE.Mesh(new THREE.PlaneGeometry(this.pageW, this.pageH), this.rightPageMat);
        this.rightSurface.rotation.x = -Math.PI / 2;
        this.rightSurface.position.set(0.65 + this.pageW / 2, this.coverThick + this.maxStack + 0.04, 0);
        this.rightGroup = new THREE.Group();
        this.rightGroup.add(this.rightStack, this.rightSurface);
        this.group.add(this.rightGroup);

        this.turningPage = new TurningPage3D(this.pageW, this.pageH);
        this.turningPage.group.position.set(0.65, this.coverThick + this.maxStack + 0.08, 0);
        this.group.add(this.turningPage.group);

        this.applyOpenPose();
    }

    setSpreadTextures(leftTex, rightTex, ratio) {
        this.leftPageMat.map = leftTex;
        this.leftPageMat.needsUpdate = true;
        this.rightPageMat.map = rightTex;
        this.rightPageMat.needsUpdate = true;
        const clamped = Math.max(0.15, Math.min(0.85, ratio));
        if (this.openProgress >= 0.99) {
            this.leftStack.scale.y = clamped;
            this.leftStack.position.y = this.coverThick + (this.maxStack * clamped) / 2;
            this.leftSurface.position.y = this.coverThick + this.maxStack * clamped + 0.04;

            const rRatio = 1.0 - clamped + 0.15;
            this.rightStack.scale.y = rRatio;
            this.rightStack.position.y = this.coverThick + (this.maxStack * rRatio) / 2;
            this.rightSurface.position.y = this.coverThick + this.maxStack * rRatio + 0.04;
            this.turningPage.group.position.y = this.coverThick + this.maxStack * rRatio + 0.08;
        }
    }

    applyOpenPose() {
        const t = this.openProgress * this.openProgress * (3 - 2 * this.openProgress);
        this.frontCover.rotation.z = Math.PI * t;
        this.frontCover.position.y = (this.coverThick + this.maxStack * 1.1) * (1 - t);
        this.leftGroup.visible = t > 0.30;
        const rScale = 1 - 0.35 * t;
        this.rightStack.scale.y = rScale;
        this.rightStack.position.y = this.coverThick + (this.maxStack * rScale) / 2;
        this.rightSurface.position.y = this.coverThick + this.maxStack * rScale + 0.04;
    }

    update(dt) {
        if (Math.abs(this.targetOpen - this.openProgress) > 0.001) {
            const delta = Math.sign(this.targetOpen - this.openProgress) * 1.45 * dt;
            if (Math.abs(delta) >= Math.abs(this.targetOpen - this.openProgress)) {
                this.openProgress = this.targetOpen;
            } else {
                this.openProgress += delta;
            }
            this.applyOpenPose();
        }
        this.turningPage.update(dt);
    }
}

// ============================================================================
// Main Library Explorer Application
// ============================================================================
class LibraryWebApp {
    constructor() {
        this.canvas = document.getElementById("scene-canvas");
        this.isTouchDevice = window.matchMedia("(pointer: coarse)").matches ||
            "ontouchstart" in window ||
            navigator.maxTouchPoints > 0;
        this.lowQuality = window.innerWidth <= 640 && this.isTouchDevice;

        try {
            this.renderer = new THREE.WebGLRenderer({
                canvas: this.canvas,
                antialias: !this.lowQuality,
                powerPreference: "high-performance"
            });
        } catch {
            this.renderer = new THREE.WebGLRenderer({ canvas: this.canvas, antialias: false });
        }
        this.applyQualitySettings();
        this.renderer.setSize(window.innerWidth, window.innerHeight);

        this.scene = new THREE.Scene();
        this.scene.background = new THREE.Color(0xaecae6);

        this.camera = new THREE.PerspectiveCamera(45, window.innerWidth / window.innerHeight, 0.2, 5000);
        this.raycaster = new THREE.Raycaster();
        this.pointer = new THREE.Vector2();

        this.nightMode = false;
        this.paused = true;
        this.touchUiEnabled = this.isTouchDevice || window.innerWidth <= 820;
        this.cameraMode = "FOLLOW_TARGET";
        this.followYaw = 0;
        this.followPitch = 0.28;
        this.followDist = 230;
        this.bookFocusDist = 42;
        this.freeCam = { x: 0, y: 195, z: 620, yaw: 0, pitch: -0.2 };

        this.obstacles = [];
        this.books = [];
        this.bookMeshes = [];
        this.readingStations = [];
        this.windowLights = [];
        this.ceilingLights = [];
        this.skyPanels = [];

        this.renderer2D = new PageContentRenderer();
        this.progressStore = this.loadStore();

        this.selectedBook = null;
        this.hoveredBook = null;
        this.carriedBook = null;
        this.tableBook = null;
        this.openBookModel = null;
        this.activeStation = null;
        this.activeChair = null;
        this.sitPhase = "NONE";
        this.sitTimer = 0;
        this.sitStartX = 0;
        this.sitStartZ = 0;
        this.currentLeftPage = 0;
        this.readingTimerSec = 0;
        this.gestureActive = false;
        this.gestureForward = true;
        this.gestureStartX = 0;
        this.gestureBias = 0;

        this.keys = new Set();
        this.joyVector = { x: 0, y: 0 };
        this.joyPointerId = null;
        this.activeCanvasPointers = new Map();
        this.lastPinchDist = null;
        this.orbitPointerId = null;
        this.orbitStart = { x: 0, y: 0 };
        this.lastPointer = { x: 0, y: 0 };

        this.buildLights();
        this.buildLibraryHall();
        this.buildBoyCharacter();
        this.bindUI();
        this.bindEvents();
        this.refreshResumeMenu();
        this.syncTouchControlsVisibility();

        this.lastTime = performance.now();
        this.animate();
    }

    applyQualitySettings() {
        const cap = this.lowQuality ? 1.0 : (this.isTouchDevice ? 1.5 : 2.0);
        this.renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, cap));
        this.renderer.shadowMap.enabled = !this.lowQuality;
    }

    loadStore() {
        try {
            return JSON.parse(localStorage.getItem(STORAGE_KEY) || "{}");
        } catch {
            return {};
        }
    }

    saveStore() {
        try {
            localStorage.setItem(STORAGE_KEY, JSON.stringify(this.progressStore));
        } catch {
            // ignore storage quota errors
        }
    }

    buildLights() {
        this.ambientLight = new THREE.AmbientLight(0xfff8ee, 0.72);
        this.scene.add(this.ambientLight);

        const dir = new THREE.DirectionalLight(0xfff5e4, 0.55);
        dir.position.set(200, 380, -250);
        this.scene.add(dir);
    }

    buildLibraryHall() {
        const floorMat = new THREE.MeshStandardMaterial({ map: createParquetTexture(), roughness: 0.72 });
        const floor = new THREE.Mesh(new THREE.BoxGeometry(ROOM_WIDTH, 12, ROOM_DEPTH), floorMat);
        floor.position.y = -6;
        this.scene.add(floor);

        const rug = new THREE.Mesh(
            new THREE.BoxGeometry(460, 1.5, 680),
            new THREE.MeshStandardMaterial({ map: createRugTexture(), roughness: 0.9 })
        );
        rug.position.set(0, 0.75, -100);
        this.scene.add(rug);

        const wallMat = new THREE.MeshStandardMaterial({ color: 0xe6dfd0, roughness: 0.9 });
        const trimMat = new THREE.MeshStandardMaterial({ color: 0x4c281c, roughness: 0.6 });

        const addWall = (w, h, d, x, y, z, mat = wallMat) => {
            const m = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat);
            m.position.set(x, y, z);
            this.scene.add(m);
            return m;
        };

        // North (-Z), West (-X), East (+X), South (+Z doorway)
        addWall(ROOM_WIDTH + 40, WALL_HEIGHT, 20, 0, WALL_HEIGHT / 2, -HALF_D - 10);
        addWall(ROOM_WIDTH, 70, 6, 0, 35, -HALF_D + 3, trimMat);
        addWall(20, WALL_HEIGHT, ROOM_DEPTH, -HALF_W - 10, WALL_HEIGHT / 2, 0);
        addWall(6, 70, ROOM_DEPTH, -HALF_W + 3, 35, 0, trimMat);
        addWall(20, WALL_HEIGHT, ROOM_DEPTH, HALF_W + 10, WALL_HEIGHT / 2, 0);
        addWall(6, 70, ROOM_DEPTH, HALF_W - 3, 35, 0, trimMat);

        const doorW = 220, doorH = 270, sideW = (ROOM_WIDTH - doorW) / 2;
        addWall(sideW, WALL_HEIGHT, 20, -doorW / 2 - sideW / 2, WALL_HEIGHT / 2, HALF_D + 10);
        addWall(sideW, WALL_HEIGHT, 20, doorW / 2 + sideW / 2, WALL_HEIGHT / 2, HALF_D + 10);
        addWall(doorW, WALL_HEIGHT - doorH, 20, 0, doorH + (WALL_HEIGHT - doorH) / 2, HALF_D + 10);
        addWall(14, doorH, 26, -doorW / 2, doorH / 2, HALF_D, trimMat);
        addWall(14, doorH, 26, doorW / 2, doorH / 2, HALF_D, trimMat);
        addWall(doorW + 28, 16, 26, 0, doorH, HALF_D, trimMat);

        // Ceiling & pendant lamps
        addWall(ROOM_WIDTH + 40, 14, ROOM_DEPTH + 40, 0, WALL_HEIGHT + 7, 0,
            new THREE.MeshStandardMaterial({ color: 0xf2eee4, roughness: 0.9 }));
        for (let z = -600; z <= 600; z += 300) {
            addWall(ROOM_WIDTH, 18, 22, 0, WALL_HEIGHT - 9, z, trimMat);
        }

        const brassMat = new THREE.MeshStandardMaterial({ color: 0xc6a252, metalness: 0.6, roughness: 0.3 });
        const bulbMat = new THREE.MeshStandardMaterial({ color: 0xfff0c3, emissive: 0xffe4a0, emissiveIntensity: 0.85 });
        for (const x of [-320, 320]) {
            for (const z of [-420, 40, 460]) {
                const rod = new THREE.Mesh(new THREE.CylinderGeometry(2.5, 2.5, 76), brassMat);
                rod.position.set(x, WALL_HEIGHT - 38, z);
                const shade = new THREE.Mesh(new THREE.CylinderGeometry(18, 28, 18), brassMat);
                shade.position.set(x, WALL_HEIGHT - 80, z);
                const bulb = new THREE.Mesh(new THREE.SphereGeometry(12, 12, 12), bulbMat);
                bulb.position.set(x, WALL_HEIGHT - 92, z);
                const pl = new THREE.PointLight(0xfff0d6, 0.7, 900, 1.4);
                pl.position.set(x, WALL_HEIGHT - 110, z);
                this.scene.add(rod, shade, bulb, pl);
                this.ceilingLights.push(pl);
            }
        }

        // Windows
        for (const z of [-380, 0, 380]) {
            for (const west of [true, false]) {
                const wx = west ? -HALF_W + 2 : HALF_W - 2;
                const sign = west ? 1 : -1;
                const skyMat = new THREE.MeshBasicMaterial({ color: 0xd0e8ff });
                const sky = new THREE.Mesh(new THREE.BoxGeometry(2, 170, 130), skyMat);
                sky.position.set(wx - sign * 2, 225, z);
                this.skyPanels.push(sky);
                const wl = new THREE.PointLight(0xd4e8ff, 0.45, 700, 1.5);
                wl.position.set(wx + sign * 80, 210, z);
                this.scene.add(sky, wl);
                this.windowLights.push(wl);

                addWall(10, 10, 142, wx, 310, z, trimMat);
                addWall(16, 12, 150, wx, 139, z, trimMat);
                addWall(10, 172, 10, wx, 225, z - 66, trimMat);
                addWall(10, 172, 10, wx, 225, z + 66, trimMat);
            }
        }

        // 9 Bookshelves (720+ books)
        const shelfDefs = [
            [-560, 380, Math.PI / 2], [-560, 0, Math.PI / 2], [-560, -380, Math.PI / 2],
            [560, 380, -Math.PI / 2], [560, 0, -Math.PI / 2], [560, -380, -Math.PI / 2],
            [-340, -725, 0], [0, -725, 0], [340, -725, 0]
        ];
        const bookMats = BOOK_PALETTE.map(c => new THREE.MeshStandardMaterial({ color: c, roughness: 0.65 }));
        const tiers = [16, 62, 108, 154, 200];
        let seq = 0;

        shelfDefs.forEach(([sx, sz, rotY]) => {
            const sg = new THREE.Group();
            sg.position.set(sx, 0, sz);
            sg.rotation.y = rotY;

            const back = new THREE.Mesh(new THREE.BoxGeometry(220, 250, 6), trimMat);
            back.position.set(0, 125, -21);
            const ls = new THREE.Mesh(new THREE.BoxGeometry(10, 250, 48), trimMat);
            ls.position.set(-105, 125, 0);
            const rs = new THREE.Mesh(new THREE.BoxGeometry(10, 250, 48), trimMat);
            rs.position.set(105, 125, 0);
            const crown = new THREE.Mesh(new THREE.BoxGeometry(230, 12, 56), trimMat);
            crown.position.set(0, 244, 0);
            sg.add(back, ls, rs, crown);

            for (const ty of tiers) {
                const board = new THREE.Mesh(new THREE.BoxGeometry(204, 6, 44), trimMat);
                board.position.set(0, ty, 0);
                sg.add(board);

                let cx = -94;
                while (cx < 88) {
                    const idx = seq++;
                    const palIdx = idx % BOOK_PALETTE.length;
                    const bw = 7 + (idx % 5);
                    const bh = 28 + (idx % 9);
                    const bd = 24 + (idx % 6);
                    if (cx + bw > 92) break;

                    const mesh = new THREE.Mesh(new THREE.BoxGeometry(bw, bh, bd), bookMats[palIdx]);
                    const lx = cx + bw / 2;
                    const ly = ty + 3 + bh / 2;
                    const lz = 5 + (idx % 4);
                    mesh.position.set(lx, ly, lz);

                    const wx = sx + lx * Math.cos(rotY) + lz * Math.sin(rotY);
                    const wz = sz - lx * Math.sin(rotY) + lz * Math.cos(rotY);

                    const book = {
                        id: `BK-${String(idx + 1).padStart(4, "0")}`,
                        title: idx < FEATURED_TITLES.length ? FEATURED_TITLES[idx] : `${FEATURED_TITLES[idx % FEATURED_TITLES.length]} (Vol. ${Math.floor(idx / FEATURED_TITLES.length) + 1})`,
                        author: AUTHORS[idx % AUTHORS.length],
                        category: CATEGORIES[idx % CATEGORIES.length],
                        description: `An illustrated ${CATEGORIES[idx % CATEGORIES.length].toLowerCase()} volume by ${AUTHORS[idx % AUTHORS.length]}.`,
                        pageCount: 12 + (idx % 9) * 4,
                        color: BOOK_PALETTE[palIdx],
                        defaultMat: bookMats[palIdx],
                        mesh,
                        homeZ: lz,
                        worldX: wx,
                        worldZ: wz,
                        pickedUp: false
                    };
                    mesh.userData.book = book;
                    sg.add(mesh);
                    this.books.push(book);
                    this.bookMeshes.push(mesh);
                    cx += bw + 1.5;
                }
            }
            this.scene.add(sg);
            const sideways = Math.abs(Math.abs(rotY) - Math.PI / 2) < 0.1;
            const hx = (sideways ? 48 : 220) / 2;
            const hz = (sideways ? 220 : 48) / 2;
            this.obstacles.push({ minX: sx - hx, maxX: sx + hx, minZ: sz - hz, maxZ: sz + hz });
        });

        // 2 Central Reading Tables & 4 Chairs
        const oakMat = new THREE.MeshStandardMaterial({ color: 0x9b6d3f, roughness: 0.65 });
        for (const [label, tz] of [["Table-1", 80], ["Table-2", -280]]) {
            const tg = new THREE.Group();
            tg.position.set(0, 0, tz);
            const top = new THREE.Mesh(new THREE.BoxGeometry(220, 8, 120), oakMat);
            top.position.y = 76;
            tg.add(top);
            for (const [lx, lz] of [[-94, -44], [94, -44], [-94, 44], [94, 44]]) {
                const leg = new THREE.Mesh(new THREE.BoxGeometry(10, 72, 10), oakMat);
                leg.position.set(lx, 36, lz);
                tg.add(leg);
            }
            const lampBase = new THREE.Mesh(new THREE.CylinderGeometry(12, 12, 4), brassMat);
            lampBase.position.set(-62, 82, -24);
            const lampStem = new THREE.Mesh(new THREE.CylinderGeometry(2.5, 2.5, 34), brassMat);
            lampStem.position.set(-62, 99, -24);
            const lampShade = new THREE.Mesh(new THREE.CylinderGeometry(12, 16, 12),
                new THREE.MeshStandardMaterial({ color: 0x22603e, roughness: 0.4 }));
            lampShade.position.set(-56, 116, -24);
            tg.add(lampBase, lampStem, lampShade);

            const bookAnchor = new THREE.Group();
            bookAnchor.position.set(0, 80, 0);
            tg.add(bookAnchor);
            this.scene.add(tg);
            this.obstacles.push({ minX: -110, maxX: 110, minZ: tz - 60, maxZ: tz + 60 });

            const makeChair = (cx, rotY, outwardSign, facingYaw) => {
                const cg = new THREE.Group();
                cg.position.set(cx, 0, tz);
                cg.rotation.y = rotY;
                const seat = new THREE.Mesh(new THREE.BoxGeometry(44, 6, 44), oakMat);
                seat.position.y = 46;
                const back = new THREE.Mesh(new THREE.BoxGeometry(44, 48, 6), oakMat);
                back.position.set(0, 72, -19);
                cg.add(seat, back);
                for (const [lx, lz] of [[-17, -17], [17, -17], [-17, 17], [17, 17]]) {
                    const leg = new THREE.Mesh(new THREE.BoxGeometry(6, 46, 6), oakMat);
                    leg.position.set(lx, 23, lz);
                    cg.add(leg);
                }
                this.scene.add(cg);
                this.obstacles.push({ minX: cx - 24, maxX: cx + 24, minZ: tz - 24, maxZ: tz + 24 });
                return { group: cg, restX: cx, restZ: tz, outwardSign, facingYaw };
            };

            const leftChair = makeChair(-144, Math.PI / 2, -1, Math.PI / 2);
            const rightChair = makeChair(144, -Math.PI / 2, 1, -Math.PI / 2);
            this.readingStations.push({ label, x: 0, z: tz, topY: 80, bookAnchor, leftChair, rightChair });
        }

        // Decorations: Checkout desk, globe stand, potted plants
        const desk = new THREE.Mesh(new THREE.BoxGeometry(180, 96, 64), trimMat);
        desk.position.set(-340, 48, 560);
        this.scene.add(desk);
        this.obstacles.push({ minX: -436, maxX: -244, minZ: 523, maxZ: 597 });

        const ped = new THREE.Mesh(new THREE.CylinderGeometry(18, 18, 92), trimMat);
        ped.position.set(340, 46, 540);
        const globe = new THREE.Mesh(new THREE.SphereGeometry(26, 18, 18),
            new THREE.MeshStandardMaterial({ color: 0x447aa8, roughness: 0.4 }));
        globe.position.set(340, 122, 540);
        this.scene.add(ped, globe);
        this.obstacles.push({ minX: 312, maxX: 368, minZ: 512, maxZ: 568 });
    }

    buildBoyCharacter() {
        this.boy = new THREE.Group();
        this.boy.position.set(0, 0, 860);
        this.boy.rotation.y = Math.PI; // facing -Z (into library)
        this.boyState = "ENTERING";
        this.walkCycle = 0;

        const skin = new THREE.MeshStandardMaterial({ color: 0xe8bc98, roughness: 0.7 });
        const hair = new THREE.MeshStandardMaterial({ color: 0x34241a, roughness: 0.8 });
        const sweater = new THREE.MeshStandardMaterial({ color: 0x2c568a, roughness: 0.7 });
        const trousers = new THREE.MeshStandardMaterial({ color: 0x423e3a, roughness: 0.8 });
        const shoeMat = new THREE.MeshStandardMaterial({ color: 0x282220, roughness: 0.5 });

        this.boyTorso = new THREE.Group();
        this.boyTorso.position.y = 72;
        const chest = new THREE.Mesh(new THREE.BoxGeometry(32, 42, 20), sweater);
        chest.position.y = 21;
        const pack = new THREE.Mesh(new THREE.BoxGeometry(24, 32, 10),
            new THREE.MeshStandardMaterial({ color: 0x8a442a }));
        pack.position.set(0, 22, -14);
        const head = new THREE.Mesh(new THREE.SphereGeometry(13.5, 16, 16), skin);
        head.position.y = 64;
        const hairTop = new THREE.Mesh(new THREE.SphereGeometry(14, 16, 16), hair);
        hairTop.position.set(0, 68, -1.5);
        hairTop.scale.y = 0.85;
        this.boyCarryAnchor = new THREE.Group();
        this.boyCarryAnchor.position.set(0, 14, 24);
        this.boyTorso.add(chest, pack, head, hairTop, this.boyCarryAnchor);

        const makeArm = (x) => {
            const p = new THREE.Group();
            p.position.set(x, 38, 0);
            const arm = new THREE.Mesh(new THREE.CylinderGeometry(4.2, 3.8, 44), sweater);
            arm.position.y = -22;
            p.add(arm);
            this.boyTorso.add(p);
            return p;
        };
        this.leftArm = makeArm(-20);
        this.rightArm = makeArm(20);

        const makeLeg = (x) => {
            const p = new THREE.Group();
            p.position.set(x, 68, 0);
            const leg = new THREE.Mesh(new THREE.CylinderGeometry(5.5, 4.5, 62), trousers);
            leg.position.y = -31;
            const shoe = new THREE.Mesh(new THREE.BoxGeometry(10.5, 6.5, 18), shoeMat);
            shoe.position.set(0, -64.5, 3.5);
            p.add(leg, shoe);
            this.boy.add(p);
            return p;
        };
        this.leftLeg = makeLeg(-9.5);
        this.rightLeg = makeLeg(9.5);
        this.boy.add(this.boyTorso);
        this.scene.add(this.boy);
    }

    bindUI() {
        this.el = {
            hudStatus: document.getElementById("hud-status"),
            hudTelemetry: document.getElementById("hud-telemetry"),
            bookInfo: document.getElementById("book-info-panel"),
            bookSwatch: document.getElementById("book-swatch"),
            bookCategory: document.getElementById("book-category"),
            bookTitle: document.getElementById("book-title"),
            bookAuthor: document.getElementById("book-author"),
            bookMeta: document.getElementById("book-meta"),
            bookDesc: document.getElementById("book-desc"),
            bookHint: document.getElementById("book-hint"),
            btnPickup: document.getElementById("btn-pickup"),
            btnCloseInfo: document.getElementById("btn-close-info"),
            readingPanel: document.getElementById("reading-panel"),
            readingTitle: document.getElementById("reading-book-title"),
            readingStatus: document.getElementById("reading-spread-status"),
            readingProgress: document.getElementById("reading-progress"),
            readingTimer: document.getElementById("reading-timer"),
            btnPrev: document.getElementById("btn-prev-page"),
            btnNext: document.getElementById("btn-next-page"),
            selectChapter: document.getElementById("select-chapter"),
            btnBookmark: document.getElementById("btn-bookmark"),
            selectBookmark: document.getElementById("select-bookmark"),
            btnOpenSettings: document.getElementById("btn-open-settings"),
            btnStandUp: document.getElementById("btn-stand-up"),
            settingsPanel: document.getElementById("settings-panel"),
            lblFontScale: document.getElementById("lbl-font-scale"),
            btnFontDown: document.getElementById("btn-font-down"),
            btnFontUp: document.getElementById("btn-font-up"),
            btnToggleTheme: document.getElementById("btn-toggle-theme"),
            btnCloseSettings: document.getElementById("btn-close-settings"),
            mainMenu: document.getElementById("main-menu"),
            menuTitle: document.getElementById("menu-title"),
            menuResumeInfo: document.getElementById("menu-resume-info"),
            btnEnter: document.getElementById("btn-enter-library"),
            btnResume: document.getElementById("btn-resume-last"),
            touchControls: document.getElementById("touch-controls"),
            joyZone: document.getElementById("joystick-zone"),
            joyKnob: document.getElementById("joystick-knob"),
            btnTouchInteract: document.getElementById("btn-touch-interact"),
            btnTouchPickup: document.getElementById("btn-touch-pickup"),
            btnHudTouch: document.getElementById("btn-hud-touch"),
            btnHudTheme: document.getElementById("btn-hud-theme"),
            btnHudCam: document.getElementById("btn-hud-cam"),
            btnHudMenu: document.getElementById("btn-hud-menu"),
            btnToggleQuality: document.getElementById("btn-toggle-quality")
        };

        this.el.btnEnter.onclick = () => {
            this.paused = false;
            this.el.mainMenu.classList.add("hidden");
            this.syncTouchControlsVisibility();
        };
        this.el.btnResume.onclick = () => {
            if (this.progressStore.lastBookId) {
                this.paused = false;
                this.el.mainMenu.classList.add("hidden");
                this.resumeBookById(this.progressStore.lastBookId);
                this.syncTouchControlsVisibility();
            }
        };
        document.getElementById("btn-menu-settings").onclick = () => this.el.settingsPanel.classList.toggle("hidden");
        this.el.btnCloseInfo.onclick = () => this.selectBook(null);
        this.el.btnPickup.onclick = () => this.handlePickupOrPlace();
        this.el.btnPrev.onclick = () => this.triggerTurn(false);
        this.el.btnNext.onclick = () => this.triggerTurn(true);
        this.el.btnBookmark.onclick = () => this.toggleBookmark();
        this.el.btnOpenSettings.onclick = () => this.el.settingsPanel.classList.toggle("hidden");
        this.el.btnStandUp.onclick = () => this.handleInteract();
        this.el.btnCloseSettings.onclick = () => this.el.settingsPanel.classList.add("hidden");

        this.el.btnTouchInteract.onclick = () => this.handleInteract();
        this.el.btnTouchPickup.onclick = () => this.handlePickupOrPlace();
        this.el.btnHudTouch.onclick = () => {
            this.touchUiEnabled = !this.touchUiEnabled;
            this.syncTouchControlsVisibility();
        };
        this.el.btnHudTheme.onclick = () => this.toggleDayNight();
        this.el.btnHudCam.onclick = () => {
            if (this.cameraMode !== "BOOK_FOCUS") {
                this.cameraMode = this.cameraMode === "FOLLOW_TARGET" ? "FREE_EXPLORE" : "FOLLOW_TARGET";
            }
        };
        this.el.btnHudMenu.onclick = () => this.togglePauseMenu();

        this.el.btnToggleQuality.textContent = `Graphics: ${this.lowQuality ? "Low" : "High"}`;
        this.el.btnToggleQuality.onclick = () => {
            this.lowQuality = !this.lowQuality;
            this.applyQualitySettings();
            this.el.btnToggleQuality.textContent = `Graphics: ${this.lowQuality ? "Low" : "High"}`;
        };

        this.el.btnFontDown.onclick = () => this.adjustFont(-0.08);
        this.el.btnFontUp.onclick = () => this.adjustFont(0.08);
        this.el.btnToggleTheme.onclick = () => this.toggleDayNight();

        this.el.selectChapter.onchange = (e) => {
            const p = Number(e.target.value);
            if (!Number.isNaN(p)) this.jumpToPage(p);
        };
        this.el.selectBookmark.onchange = (e) => {
            const p = Number(e.target.value);
            if (!Number.isNaN(p)) this.jumpToPage(p);
        };
    }

    togglePauseMenu() {
        this.paused = !this.paused;
        this.el.menuTitle.textContent = this.paused ? "Simulation Paused" : "AR Library Explorer";
        this.el.btnEnter.textContent = "Resume Exploration";
        this.el.mainMenu.classList.toggle("hidden", !this.paused);
        if (this.paused) this.refreshResumeMenu();
        this.syncTouchControlsVisibility();
    }

    syncTouchControlsVisibility() {
        const show = this.touchUiEnabled && !this.paused && this.cameraMode !== "BOOK_FOCUS";
        this.el.touchControls.classList.toggle("hidden", !show);
    }

    bindEvents() {
        window.addEventListener("resize", () => {
            this.camera.aspect = window.innerWidth / window.innerHeight;
            this.camera.updateProjectionMatrix();
            this.renderer.setSize(window.innerWidth, window.innerHeight);
            this.syncTouchControlsVisibility();
        });

        window.addEventListener("keydown", (e) => {
            this.keys.add(e.code);
            if (e.code === "Escape") {
                this.togglePauseMenu();
            } else if (!this.paused) {
                if (e.code === "KeyE") this.handleInteract();
                else if (e.code === "Space") { e.preventDefault(); this.handlePickupOrPlace(); }
                else if (e.code === "KeyV") {
                    this.cameraMode = this.cameraMode === "FOLLOW_TARGET" ? "FREE_EXPLORE" : "FOLLOW_TARGET";
                    this.syncTouchControlsVisibility();
                } else if (e.code === "KeyL") this.toggleDayNight();
                else if (e.code === "KeyB" && this.cameraMode === "BOOK_FOCUS") this.toggleBookmark();
                else if (e.code === "ArrowRight" && this.cameraMode === "BOOK_FOCUS") this.triggerTurn(true);
                else if (e.code === "ArrowLeft" && this.cameraMode === "BOOK_FOCUS") this.triggerTurn(false);
            }
        });
        window.addEventListener("keyup", (e) => this.keys.delete(e.code));

        // Virtual Thumbstick (multi-touch safe)
        const updateJoystick = (clientX, clientY) => {
            const rect = this.el.joyZone.getBoundingClientRect();
            const cx = rect.left + rect.width / 2;
            const cy = rect.top + rect.height / 2;
            const maxR = rect.width * 0.36;
            let dx = clientX - cx;
            let dy = clientY - cy;
            const dist = Math.hypot(dx, dy);
            if (dist > maxR) {
                dx = (dx / dist) * maxR;
                dy = (dy / dist) * maxR;
            }
            this.el.joyKnob.style.transform = `translate(${dx}px, ${dy}px)`;
            this.joyVector.x = dx / maxR;
            this.joyVector.y = -dy / maxR; // up = positive forward
        };

        this.el.joyZone.addEventListener("pointerdown", (e) => {
            if (this.joyPointerId !== null) return;
            this.joyPointerId = e.pointerId;
            this.el.joyZone.setPointerCapture(e.pointerId);
            updateJoystick(e.clientX, e.clientY);
        });
        this.el.joyZone.addEventListener("pointermove", (e) => {
            if (e.pointerId === this.joyPointerId) updateJoystick(e.clientX, e.clientY);
        });
        const releaseJoy = (e) => {
            if (e.pointerId !== this.joyPointerId) return;
            this.joyPointerId = null;
            this.joyVector.x = 0;
            this.joyVector.y = 0;
            this.el.joyKnob.style.transform = "translate(0px, 0px)";
        };
        this.el.joyZone.addEventListener("pointerup", releaseJoy);
        this.el.joyZone.addEventListener("pointercancel", releaseJoy);

        // Multi-touch pinch zoom + single-pointer orbit / page-swipe
        this.canvas.addEventListener("pointerdown", (e) => {
            if (this.paused) return;
            this.activeCanvasPointers.set(e.pointerId, { x: e.clientX, y: e.clientY });

            if (this.activeCanvasPointers.size === 2) {
                const pts = Array.from(this.activeCanvasPointers.values());
                this.lastPinchDist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
                this.orbitPointerId = null;
                return;
            }

            if (this.cameraMode === "BOOK_FOCUS" && this.openBookModel && this.openBookModel.openProgress >= 0.99) {
                const rightHalf = e.clientX >= window.innerWidth * 0.5;
                const bias = Math.max(-1, Math.min(1, (window.innerHeight * 0.5 - e.clientY) / (window.innerHeight * 0.32)));
                if (this.startGrab(rightHalf, bias, e.clientX)) return;
            }
            this.orbitPointerId = e.pointerId;
            this.orbitStart = { x: e.clientX, y: e.clientY };
            this.lastPointer = { x: e.clientX, y: e.clientY };
        });

        this.canvas.addEventListener("pointermove", (e) => {
            if (this.activeCanvasPointers.has(e.pointerId)) {
                this.activeCanvasPointers.set(e.pointerId, { x: e.clientX, y: e.clientY });
            }

            if (this.activeCanvasPointers.size === 2 && this.lastPinchDist !== null) {
                const pts = Array.from(this.activeCanvasPointers.values());
                const dist = Math.hypot(pts[0].x - pts[1].x, pts[0].y - pts[1].y);
                const delta = this.lastPinchDist - dist;
                this.lastPinchDist = dist;
                if (this.cameraMode === "FOLLOW_TARGET") {
                    this.followDist = Math.max(110, Math.min(420, this.followDist + delta * 0.75));
                } else if (this.cameraMode === "BOOK_FOCUS") {
                    this.bookFocusDist = Math.max(30, Math.min(72, this.bookFocusDist + delta * 0.14));
                }
                return;
            }

            if (this.gestureActive) {
                const span = Math.max(180, window.innerWidth * 0.40);
                const dx = e.clientX - this.gestureStartX;
                const pull = this.gestureForward ? -dx / span : dx / span;
                const bias = Math.max(-1, Math.min(1, (window.innerHeight * 0.5 - e.clientY) / (window.innerHeight * 0.35)));
                this.openBookModel.turningPage.dragTo(pull, bias * 0.4 + this.gestureBias * 0.6);
                return;
            }

            if (e.pointerId === this.orbitPointerId && !this.paused) {
                const dx = e.clientX - this.lastPointer.x;
                const dy = e.clientY - this.lastPointer.y;
                this.lastPointer = { x: e.clientX, y: e.clientY };
                if (this.cameraMode === "FOLLOW_TARGET") {
                    this.followYaw -= dx * 0.0045;
                    this.followPitch = Math.max(-0.15, Math.min(0.95, this.followPitch + dy * 0.0035));
                } else if (this.cameraMode === "FREE_EXPLORE") {
                    this.freeCam.yaw -= dx * 0.0045;
                    this.freeCam.pitch = Math.max(-1.1, Math.min(1.1, this.freeCam.pitch - dy * 0.0035));
                }
            }
        });

        const endCanvasPointer = (e) => {
            this.activeCanvasPointers.delete(e.pointerId);
            if (this.activeCanvasPointers.size < 2) this.lastPinchDist = null;

            if (this.gestureActive) {
                this.gestureActive = false;
                this.openBookModel.turningPage.releaseGrab();
                return;
            }
            if (e.pointerId === this.orbitPointerId) {
                this.orbitPointerId = null;
                if (Math.hypot(e.clientX - this.orbitStart.x, e.clientY - this.orbitStart.y) < 8 &&
                    this.cameraMode !== "BOOK_FOCUS" && !this.paused) {
                    this.pickBookAt(e.clientX, e.clientY);
                }
            }
        };
        this.canvas.addEventListener("pointerup", endCanvasPointer);
        this.canvas.addEventListener("pointercancel", endCanvasPointer);

        this.canvas.addEventListener("wheel", (e) => {
            if (this.cameraMode === "FOLLOW_TARGET") {
                this.followDist = Math.max(110, Math.min(420, this.followDist + e.deltaY * 0.25));
            } else if (this.cameraMode === "BOOK_FOCUS") {
                this.bookFocusDist = Math.max(30, Math.min(72, this.bookFocusDist + e.deltaY * 0.05));
            }
        }, { passive: true });
    }

    pickBookAt(cx, cy) {
        this.pointer.x = (cx / window.innerWidth) * 2 - 1;
        this.pointer.y = -(cy / window.innerHeight) * 2 + 1;
        this.raycaster.setFromCamera(this.pointer, this.camera);
        const hits = this.raycaster.intersectObjects(this.bookMeshes, false);
        if (hits.length > 0 && hits[0].object.userData.book && !hits[0].object.userData.book.pickedUp) {
            this.selectBook(hits[0].object.userData.book);
        }
    }

    selectBook(book) {
        if (this.selectedBook && !this.selectedBook.pickedUp) {
            this.selectedBook.mesh.material = this.selectedBook.defaultMat;
            this.selectedBook.mesh.position.z = this.selectedBook.homeZ;
        }
        this.selectedBook = book;
        if (!book) {
            this.el.bookInfo.classList.add("hidden");
            return;
        }
        book.mesh.material = new THREE.MeshStandardMaterial({ color: 0xffde70, emissive: 0x705010 });
        book.mesh.position.z = book.homeZ + 7.5;

        const hex = `#${book.color.toString(16).padStart(6, "0")}`;
        this.el.bookSwatch.style.background = hex;
        this.el.bookCategory.textContent = book.category.toUpperCase();
        this.el.bookTitle.textContent = book.title;
        this.el.bookAuthor.textContent = `By ${book.author}`;
        this.el.bookMeta.textContent = `${book.id} | ${book.pageCount} pages`;
        this.el.bookDesc.textContent = book.description;

        const inRange = Math.hypot(book.worldX - this.boy.position.x, book.worldZ - this.boy.position.z) <= 125;
        this.el.btnPickup.disabled = !inRange;
        this.el.bookHint.textContent = inRange
            ? "Within reach — press SPACE to pick up."
            : "Walk closer to this shelf and press SPACE.";
        this.el.bookHint.style.color = inRange ? "#9ae0a8" : "#f5ce7e";
        this.el.bookInfo.classList.remove("hidden");
    }

    handleInteract() {
        if (this.boyState === "ENTERING") return;
        if (this.sitPhase === "SEATED") {
            this.cameraMode = "FOLLOW_TARGET";
            this.el.readingPanel.classList.add("hidden");
            this.el.settingsPanel.classList.add("hidden");
            if (this.openBookModel) this.openBookModel.targetOpen = 0;
            this.sitPhase = "STANDING_UP";
            this.sitTimer = 0;
            this.sitStartX = this.boy.position.x;
            this.sitStartZ = this.boy.position.z;
            this.syncTouchControlsVisibility();
            return;
        }
        if (this.sitPhase !== "NONE") return;

        const bx = this.boy.position.x, bz = this.boy.position.z;
        const nearStation = this.readingStations.find(s => Math.hypot(s.x - bx, s.z - bz) <= 210);
        if (nearStation) {
            this.activeStation = nearStation;
            const dL = Math.hypot(nearStation.leftChair.restX - bx, nearStation.leftChair.restZ - bz);
            const dR = Math.hypot(nearStation.rightChair.restX - bx, nearStation.rightChair.restZ - bz);
            this.activeChair = dL <= dR ? nearStation.leftChair : nearStation.rightChair;
            this.sitPhase = "PULLING_CHAIR";
            this.sitTimer = 0;
            this.sitStartX = bx;
            this.sitStartZ = bz;
            return;
        }

        let best = null, bestD = 125;
        for (const b of this.books) {
            if (b.pickedUp) continue;
            const d = Math.hypot(b.worldX - bx, b.worldZ - bz);
            if (d < bestD) { bestD = d; best = b; }
        }
        if (best) this.selectBook(best);
    }

    handlePickupOrPlace() {
        if (this.sitPhase === "SEATED" && this.tableBook) {
            this.openTableBook();
            return;
        }
        const bx = this.boy.position.x, bz = this.boy.position.z;
        if (this.carriedBook) {
            const nearStation = this.readingStations.find(s => Math.hypot(s.x - bx, s.z - bz) <= 200);
            if (nearStation) {
                this.placeCarriedOnTable(nearStation, this.activeChair);
            }
            return;
        }

        let target = this.selectedBook;
        if (!target || Math.hypot(target.worldX - bx, target.worldZ - bz) > 125) {
            let bestD = 125;
            for (const b of this.books) {
                if (b.pickedUp) continue;
                const d = Math.hypot(b.worldX - bx, b.worldZ - bz);
                if (d < bestD) { bestD = d; target = b; }
            }
        }
        if (!target) return;

        target.pickedUp = true;
        target.mesh.visible = false;
        this.selectBook(null);
        this.carriedBook = target;
        this.boyState = "CARRYING";

        const prop = new THREE.Mesh(
            new THREE.BoxGeometry(22, 6, 28),
            new THREE.MeshStandardMaterial({ color: target.color })
        );
        prop.rotation.x = 0.45;
        this.boyCarryAnchor.clear();
        this.boyCarryAnchor.add(prop);
    }

    placeCarriedOnTable(station, chair) {
        if (!this.carriedBook) return;
        this.boyCarryAnchor.clear();
        this.tableBook = this.carriedBook;
        this.carriedBook = null;
        this.activeStation = station;
        this.openBookModel = null;
        this.boyState = this.sitPhase === "SEATED" ? "READING" : "IDLE";

        const prop = new THREE.Mesh(
            new THREE.BoxGeometry(22, 6, 28),
            new THREE.MeshStandardMaterial({ color: this.tableBook.color })
        );
        prop.position.set(chair ? chair.outwardSign * 44 : -44, 3, 0);
        station.bookAnchor.clear();
        station.bookAnchor.add(prop);
    }

    openTableBook() {
        if (!this.tableBook || !this.activeStation) return;
        if (!this.openBookModel) {
            this.openBookModel = new Book3DModel(this.tableBook);
            const sign = this.activeChair ? this.activeChair.outwardSign : -1;
            this.openBookModel.group.position.set(sign * 44, 0, 0);
            // Book-local +Z is the reader's side (page tops point to -Z); rotate so it faces the seated reader.
            this.openBookModel.group.rotation.y = sign < 0 ? -Math.PI / 2 : Math.PI / 2;
            this.activeStation.bookAnchor.clear();
            this.activeStation.bookAnchor.add(this.openBookModel.group);

            const saved = this.getBookProgress(this.tableBook.id);
            this.currentLeftPage = saved.currentPage || 0;
            this.readingTimerSec = saved.readingSeconds || 0;

            this.openBookModel.turningPage.onComplete = (committed, forward) => {
                if (committed) {
                    this.currentLeftPage = Math.max(0, Math.min(this.tableBook.pageCount,
                        this.currentLeftPage + (forward ? 2 : -2)));
                    this.persistCurrentBook();
                }
                this.refreshSpread();
            };
            this.populateReadingPanel();
            this.refreshSpread();
        }
        this.openBookModel.targetOpen = 1;
        this.cameraMode = "BOOK_FOCUS";
        this.el.readingPanel.classList.remove("hidden");
        this.syncTouchControlsVisibility();
    }

    getBookProgress(bookId) {
        this.progressStore.books = this.progressStore.books || {};
        this.progressStore.books[bookId] = this.progressStore.books[bookId] || {
            currentPage: 0, readingSeconds: 0, bookmarks: []
        };
        return this.progressStore.books[bookId];
    }

    persistCurrentBook() {
        if (!this.tableBook) return;
        const rec = this.getBookProgress(this.tableBook.id);
        rec.currentPage = this.currentLeftPage;
        rec.readingSeconds = this.readingTimerSec;
        this.progressStore.lastBookId = this.tableBook.id;
        this.saveStore();
        this.refreshResumeMenu();
    }

    refreshResumeMenu() {
        const id = this.progressStore.lastBookId;
        const book = id ? this.books.find(b => b.id === id) : null;
        if (book) {
            const rec = this.getBookProgress(id);
            this.el.menuResumeInfo.textContent = `Last Read: "${book.title}" — Page ${rec.currentPage} / ${book.pageCount}`;
            this.el.btnResume.disabled = false;
        } else {
            this.el.btnResume.disabled = true;
        }
    }

    resumeBookById(bookId) {
        const book = this.books.find(b => b.id === bookId);
        if (!book) return;
        const station = this.readingStations[0];
        const chair = station.leftChair;
        this.activeStation = station;
        this.activeChair = chair;
        const seatX = chair.restX + chair.outwardSign * 10;
        chair.group.position.x = seatX;
        this.boy.position.set(seatX, 0, chair.restZ);
        this.boy.rotation.y = chair.facingYaw;
        this.boyState = "READING";
        this.sitPhase = "SEATED";
        book.pickedUp = true;
        book.mesh.visible = false;
        this.tableBook = book;
        this.openBookModel = null;
        this.openTableBook();
        this.openBookModel.openProgress = 1;
        this.openBookModel.applyOpenPose();
    }

    canTurn(forward) {
        if (!this.tableBook) return false;
        return forward ? (this.currentLeftPage + 2 <= this.tableBook.pageCount) : (this.currentLeftPage >= 2);
    }

    prepareTurnTextures(forward) {
        const b = this.tableBook;
        const marks = this.getBookProgress(b.id).bookmarks;
        if (forward) {
            const cR = this.currentLeftPage + 1, nL = this.currentLeftPage + 2, nR = this.currentLeftPage + 3;
            this.openBookModel.turningPage.setTextures(
                this.renderer2D.renderPageTexture(b, cR, false, marks.includes(cR)),
                this.renderer2D.renderPageTexture(b, nL, true, marks.includes(nL))
            );
            this.openBookModel.rightPageMat.map = this.renderer2D.renderPageTexture(b, nR, false, marks.includes(nR));
            this.openBookModel.rightPageMat.needsUpdate = true;
        } else {
            const cL = this.currentLeftPage, pR = this.currentLeftPage - 1, pL = this.currentLeftPage - 2;
            this.openBookModel.turningPage.setTextures(
                this.renderer2D.renderPageTexture(b, pR, false, marks.includes(pR)),
                this.renderer2D.renderPageTexture(b, cL, true, marks.includes(cL))
            );
            this.openBookModel.leftPageMat.map = this.renderer2D.renderPageTexture(b, pL, true, marks.includes(pL));
            this.openBookModel.leftPageMat.needsUpdate = true;
        }
    }

    startGrab(forward, bias, clientX) {
        if (!this.canTurn(forward) || this.openBookModel.turningPage.isBusy()) return false;
        this.prepareTurnTextures(forward);
        if (this.openBookModel.turningPage.beginGrab(forward, bias)) {
            this.gestureActive = true;
            this.gestureForward = forward;
            this.gestureStartX = clientX;
            this.gestureBias = bias;
            return true;
        }
        return false;
    }

    triggerTurn(forward) {
        if (!this.openBookModel || !this.canTurn(forward) || this.openBookModel.turningPage.isBusy()) return;
        this.prepareTurnTextures(forward);
        this.openBookModel.turningPage.triggerAnimatedTurn(forward, 0.75);
    }

    jumpToPage(p) {
        if (!this.tableBook || !this.openBookModel) return;
        const maxEven = this.tableBook.pageCount % 2 === 0 ? this.tableBook.pageCount : this.tableBook.pageCount - 1;
        const clamped = Math.max(0, Math.min(maxEven, p));
        this.currentLeftPage = clamped % 2 === 0 ? clamped : clamped - 1;
        this.persistCurrentBook();
        this.refreshSpread();
    }

    toggleBookmark() {
        if (!this.tableBook) return;
        const marks = this.getBookProgress(this.tableBook.id).bookmarks;
        const page = Math.min(this.tableBook.pageCount, Math.max(1, this.currentLeftPage + 1));
        const idx = marks.indexOf(page);
        if (idx >= 0) marks.splice(idx, 1);
        else { marks.push(page); marks.sort((a, b) => a - b); }
        this.saveStore();
        this.populateReadingPanel();
        this.refreshSpread();
    }

    populateReadingPanel() {
        const b = this.tableBook;
        this.el.readingTitle.textContent = `${b.title} — ${b.author}`;
        this.el.selectChapter.innerHTML = `<option value="">Chapters...</option>` +
            this.renderer2D.getChapters(b).map(c => `<option value="${c.startPage}">Ch. ${c.chapterNumber}: ${c.title} (p.${c.startPage})</option>`).join("");
        const marks = this.getBookProgress(b.id).bookmarks;
        this.el.selectBookmark.innerHTML = `<option value="">Bookmarks (${marks.length})...</option>` +
            marks.map(p => `<option value="${p}">Page ${p}</option>`).join("");
    }

    refreshSpread() {
        if (!this.tableBook || !this.openBookModel) return;
        const b = this.tableBook;
        const marks = this.getBookProgress(b.id).bookmarks;
        const lTex = this.renderer2D.renderPageTexture(b, this.currentLeftPage, true, marks.includes(this.currentLeftPage));
        const rTex = this.renderer2D.renderPageTexture(b, this.currentLeftPage + 1, false, marks.includes(this.currentLeftPage + 1));
        const frac = Math.min(1, Math.max(1, this.currentLeftPage + 1) / b.pageCount);
        this.openBookModel.setSpreadTextures(lTex, rTex, frac);

        this.el.readingStatus.textContent = `Spread ${this.currentLeftPage}-${Math.min(this.currentLeftPage + 1, b.pageCount)} / ${b.pageCount} (${Math.round(frac * 100)}%)`;
        this.el.readingProgress.value = frac;
        const marked = marks.includes(this.currentLeftPage) || marks.includes(this.currentLeftPage + 1);
        this.el.btnBookmark.textContent = marked ? "Bookmarked *" : "Bookmark";
    }

    adjustFont(delta) {
        this.renderer2D.fontScale = Math.max(0.85, Math.min(1.30, this.renderer2D.fontScale + delta));
        this.renderer2D.clearCache();
        this.el.lblFontScale.textContent = `Font Scale: ${Math.round(this.renderer2D.fontScale * 100)}%`;
        this.refreshSpread();
    }

    toggleDayNight() {
        this.nightMode = !this.nightMode;
        this.renderer2D.nightMode = this.nightMode;
        this.renderer2D.clearCache();
        this.scene.background = new THREE.Color(this.nightMode ? 0x121622 : 0xaecae6);
        this.ambientLight.intensity = this.nightMode ? 0.36 : 0.72;
        for (const wl of this.windowLights) wl.visible = !this.nightMode;
        for (const sp of this.skyPanels) sp.material.color.setHex(this.nightMode ? 0x16203e : 0xd0e8ff);
        this.el.btnToggleTheme.textContent = this.nightMode ? "Reading Mode: Night" : "Reading Mode: Day";
        this.refreshSpread();
    }

    isBlocked(x, z, r = 24) {
        if (x - r < -HALF_W + 24 || x + r > HALF_W - 24 || z - r < -HALF_D + 24 || z + r > HALF_D - 24) return true;
        return this.obstacles.some(o => x >= o.minX - r && x <= o.maxX + r && z >= o.minZ - r && z <= o.maxZ + r);
    }

    updateSit(dt) {
        if (this.sitPhase === "NONE" || this.sitPhase === "SEATED") return;
        this.sitTimer += dt;
        const c = this.activeChair;
        if (this.sitPhase === "PULLING_CHAIR") {
            const t = Math.min(1, this.sitTimer / 0.40);
            c.group.position.x = c.restX + c.outwardSign * 26 * t;
            this.boy.position.x = this.sitStartX + (c.restX + c.outwardSign * 38 - this.sitStartX) * t;
            this.boy.position.z = this.sitStartZ + (c.restZ - this.sitStartZ) * t;
            this.boy.rotation.y = c.facingYaw;
            if (t >= 1) { this.sitPhase = "SITTING_DOWN"; this.sitTimer = 0; this.sitStartX = this.boy.position.x; }
        } else if (this.sitPhase === "SITTING_DOWN") {
            const t = Math.min(1, this.sitTimer / 0.45);
            const targetX = c.restX + c.outwardSign * 10;
            c.group.position.x = c.restX + c.outwardSign * (26 - 16 * t);
            this.boy.position.x = this.sitStartX + (targetX - this.sitStartX) * t;
            this.boyState = "SITTING";
            if (t >= 1) {
                this.sitPhase = "SEATED";
                if (this.carriedBook) this.placeCarriedOnTable(this.activeStation, c);
                if (this.tableBook) this.openTableBook();
            }
        } else if (this.sitPhase === "STANDING_UP") {
            const t = Math.min(1, this.sitTimer / 0.40);
            c.group.position.x = c.restX + c.outwardSign * (10 * (1 - t));
            this.boy.position.x = this.sitStartX + (c.restX + c.outwardSign * 44 - this.sitStartX) * t;
            this.boyState = this.carriedBook ? "CARRYING" : "IDLE";
            if (t >= 1) this.sitPhase = "NONE";
        }
    }

    updateBoy(dt) {
        if (this.boyState === "ENTERING") {
            this.boy.position.z -= 150 * dt;
            this.walkCycle += dt * 8;
            if (this.boy.position.z <= 635) {
                this.boy.position.z = 635;
                this.boyState = "IDLE";
            }
        } else if (this.sitPhase === "NONE" && this.cameraMode === "FOLLOW_TARGET") {
            const keyFwd = (this.keys.has("KeyW") ? 1 : 0) - (this.keys.has("KeyS") ? 1 : 0);
            const keyRight = (this.keys.has("KeyD") ? 1 : 0) - (this.keys.has("KeyA") ? 1 : 0);
            const fwd = Math.abs(this.joyVector.y) > 0.12 ? this.joyVector.y : keyFwd;
            const right = Math.abs(this.joyVector.x) > 0.12 ? this.joyVector.x : keyRight;
            let moving = false;
            if (fwd !== 0 || right !== 0) {
                const fx = -Math.sin(this.followYaw), fz = -Math.cos(this.followYaw);
                const rx = Math.cos(this.followYaw), rz = -Math.sin(this.followYaw);
                let dx = fx * fwd + rx * right, dz = fz * fwd + rz * right;
                const len = Math.hypot(dx, dz);
                if (len > 0.001) {
                    const mag = Math.min(1, len);
                    dx /= len; dz /= len;
                    this.boy.rotation.y = Math.atan2(dx, dz);
                    const nx = this.boy.position.x + dx * 175 * mag * dt;
                    const nz = this.boy.position.z + dz * 175 * mag * dt;
                    if (!this.isBlocked(nx, this.boy.position.z)) { this.boy.position.x = nx; moving = true; }
                    if (!this.isBlocked(this.boy.position.x, nz)) { this.boy.position.z = nz; moving = true; }
                }
            }
            this.boyState = this.carriedBook ? "CARRYING" : (moving ? "WALKING" : "IDLE");
            if (moving) this.walkCycle += dt * 8.2;
        }

        // Update contextual touch button labels
        if (this.touchUiEnabled) {
            const nearTable = this.readingStations.some(s =>
                Math.hypot(s.x - this.boy.position.x, s.z - this.boy.position.z) <= 210);
            this.el.btnTouchInteract.textContent = this.sitPhase === "SEATED"
                ? "Stand Up"
                : nearTable ? "Sit at Table" : "Select Book";
            this.el.btnTouchPickup.textContent = this.carriedBook
                ? (nearTable ? "Place Book" : "Carrying")
                : "Pick Up Book";
        }

        // Procedural pose
        const seated = this.boyState === "SITTING" || this.boyState === "READING";
        if (seated) {
            this.boyTorso.position.y = 57;
            this.boyTorso.rotation.x = this.boyState === "READING" ? 0.24 : 0.06;
            this.leftLeg.position.y = 53; this.rightLeg.position.y = 53;
            this.leftLeg.rotation.x = -1.45; this.rightLeg.rotation.x = -1.45;
            this.leftArm.rotation.x = -0.85; this.rightArm.rotation.x = -0.85;
        } else {
            this.boyTorso.position.y = 72;
            this.boyTorso.rotation.x = 0;
            this.leftLeg.position.y = 68; this.rightLeg.position.y = 68;
            const swing = (this.boyState === "WALKING" || this.boyState === "ENTERING" || (this.boyState === "CARRYING" && (this.keys.has("KeyW") || this.keys.has("KeyS") || this.keys.has("KeyA") || this.keys.has("KeyD") || Math.hypot(this.joyVector.x, this.joyVector.y) > 0.12)))
                ? Math.sin(this.walkCycle) * 0.55 : 0;
            this.leftLeg.rotation.x = swing;
            this.rightLeg.rotation.x = -swing;
            if (this.boyState === "CARRYING") {
                this.leftArm.rotation.x = -0.85; this.rightArm.rotation.x = -0.85;
            } else {
                this.leftArm.rotation.x = -swing * 0.8; this.rightArm.rotation.x = swing * 0.8;
            }
        }
    }

    updateCamera(dt) {
        if (this.cameraMode === "BOOK_FOCUS" && this.activeStation) {
            const sign = this.activeChair ? this.activeChair.outwardSign : -1;
            const bx = this.activeStation.x + sign * 44;
            const by = this.activeStation.topY + 2;
            const bz = this.activeStation.z;
            const dirX = sign < 0 ? 1 : -1;
            const portraitScale = this.camera.aspect < 1.0 ? 1.0 / Math.max(0.50, this.camera.aspect * 1.12) : 1.0;
            const dist = this.bookFocusDist * portraitScale;
            this.camera.position.lerp(new THREE.Vector3(bx - dirX * (19 * portraitScale), by + dist * 0.88, bz), Math.min(1, dt * 8));
            this.camera.lookAt(bx, by, bz);
        } else if (this.cameraMode === "FOLLOW_TARGET") {
            const lx = this.boy.position.x, ly = 118, lz = this.boy.position.z;
            const cx = lx + Math.sin(this.followYaw) * Math.cos(this.followPitch) * this.followDist;
            const cy = ly + Math.sin(this.followPitch) * this.followDist;
            const cz = lz + Math.cos(this.followYaw) * Math.cos(this.followPitch) * this.followDist;
            this.camera.position.lerp(new THREE.Vector3(cx, Math.max(25, cy), cz), Math.min(1, dt * 10));
            this.camera.lookAt(lx, ly, lz);
        } else {
            const sp = 340 * dt;
            const fwd = (this.keys.has("KeyW") ? 1 : 0) - (this.keys.has("KeyS") ? 1 : 0);
            const str = (this.keys.has("KeyD") ? 1 : 0) - (this.keys.has("KeyA") ? 1 : 0);
            this.freeCam.x += (-Math.sin(this.freeCam.yaw) * fwd + Math.cos(this.freeCam.yaw) * str) * sp;
            this.freeCam.z += (-Math.cos(this.freeCam.yaw) * fwd - Math.sin(this.freeCam.yaw) * str) * sp;
            this.camera.position.set(this.freeCam.x, this.freeCam.y, this.freeCam.z);
            this.camera.lookAt(
                this.freeCam.x - Math.sin(this.freeCam.yaw) * 100,
                this.freeCam.y + Math.sin(this.freeCam.pitch) * 100,
                this.freeCam.z - Math.cos(this.freeCam.yaw) * 100
            );
        }
    }

    animate = () => {
        requestAnimationFrame(this.animate);
        const now = performance.now();
        const dt = Math.min(0.05, (now - this.lastTime) / 1000);
        this.lastTime = now;

        if (!this.paused) {
            this.updateSit(dt);
            this.updateBoy(dt);
            if (this.openBookModel) this.openBookModel.update(dt);
            if (this.cameraMode === "BOOK_FOCUS" && this.tableBook) {
                this.readingTimerSec += dt;
                const mins = String(Math.floor(this.readingTimerSec / 60)).padStart(2, "0");
                const secs = String(Math.floor(this.readingTimerSec % 60)).padStart(2, "0");
                this.el.readingTimer.textContent = `Time: ${mins}:${secs}`;
            }
        }
        this.updateCamera(dt);

        this.el.hudStatus.textContent = `WebGL 3D: OK | Cam: ${this.cameraMode} | Light: ${this.nightMode ? "NIGHT" : "DAY"} | Books: ${this.books.length}`;
        this.el.hudTelemetry.textContent = `State: ${this.boyState} | Pos (${Math.round(this.boy.position.x)}, ${Math.round(this.boy.position.z)})${this.carriedBook ? ` | Carrying: ${this.carriedBook.title}` : ""}`;

        this.renderer.render(this.scene, this.camera);
    };
}

new LibraryWebApp();
