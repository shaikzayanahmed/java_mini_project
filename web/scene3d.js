import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';

export class EvStation3D {
  constructor(container, onBayClick) {
    this.container = container;
    this.onBayClick = onBayClick;
    this.bayObjects = new Map(); // bayId -> { padMat, ledMat, ringMesh, data, position, rotationY, vehicleEntry }
    this.clickables = [];
    this.hoveredBayId = null;

    this.initScene();
    this.buildEnvironment();
    this.buildStations();
    this.setupInteraction();
    this.animate();
  }

  initScene() {
    const width = this.container.clientWidth || 900;
    const height = this.container.clientHeight || 500;

    this.scene = new THREE.Scene();
    this.scene.background = new THREE.Color(0x0b1220);
    this.scene.fog = new THREE.Fog(0x0b1220, 28, 65);

    this.camera = new THREE.PerspectiveCamera(45, width / height, 0.1, 120);
    this.camera.position.set(16, 13, 18);

    this.renderer = new THREE.WebGLRenderer({ antialias: true });
    this.renderer.setSize(width, height);
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2));
    this.renderer.shadowMap.enabled = true;
    this.renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    this.container.appendChild(this.renderer.domElement);

    this.controls = new OrbitControls(this.camera, this.renderer.domElement);
    this.controls.enableDamping = true;
    this.controls.dampingFactor = 0.06;
    this.controls.maxPolarAngle = Math.PI / 2.15;
    this.controls.minDistance = 8;
    this.controls.maxDistance = 38;
    this.controls.target.set(0, 0.5, 0);

    // Lighting
    const hemi = new THREE.HemisphereLight(0xdbeafe, 0x1e293b, 0.75);
    this.scene.add(hemi);

    const sun = new THREE.DirectionalLight(0xffffff, 1.25);
    sun.position.set(14, 22, 12);
    sun.castShadow = true;
    sun.shadow.mapSize.width = 2048;
    sun.shadow.mapSize.height = 2048;
    sun.shadow.camera.near = 2;
    sun.shadow.camera.far = 55;
    sun.shadow.camera.left = -20;
    sun.shadow.camera.right = 20;
    sun.shadow.camera.top = 20;
    sun.shadow.camera.bottom = -20;
    this.scene.add(sun);

    window.addEventListener('resize', () => this.handleResize());
  }

  handleResize() {
    if (!this.container) return;
    const w = this.container.clientWidth;
    const h = this.container.clientHeight;
    if (w === 0 || h === 0) return;
    this.camera.aspect = w / h;
    this.camera.updateProjectionMatrix();
    this.renderer.setSize(w, h);
  }

  buildEnvironment() {
    // Ground asphalt
    const groundGeo = new THREE.PlaneGeometry(54, 46);
    const groundMat = new THREE.MeshStandardMaterial({ color: 0x1a2232, roughness: 0.9, metalness: 0.05 });
    const ground = new THREE.Mesh(groundGeo, groundMat);
    ground.rotation.x = -Math.PI / 2;
    ground.receiveShadow = true;
    this.scene.add(ground);

    // Subtle driving lane markings
    const laneMat = new THREE.MeshBasicMaterial({ color: 0x334155 });
    for (let z = -8; z <= 8; z += 8) {
      const strip = new THREE.Mesh(new THREE.PlaneGeometry(22, 0.12), laneMat);
      strip.rotation.x = -Math.PI / 2;
      strip.position.set(0, 0.01, z + 3.2);
      this.scene.add(strip);
    }
  }

  buildStations() {
    const stationZPositions = [-8, 0, 8];
    const bayXPositions = [-6.3, -2.1, 2.1, 6.3];

    stationZPositions.forEach((zPos, sIdx) => {
      // Solar canopy roof over each station row
      const canopyGroup = new THREE.Group();
      const pillarMat = new THREE.MeshStandardMaterial({ color: 0x475569, metalness: 0.6, roughness: 0.4 });

      [-7.8, 0, 7.8].forEach(px => {
        const pillar = new THREE.Mesh(new THREE.CylinderGeometry(0.14, 0.16, 3.6, 12), pillarMat);
        pillar.position.set(px, 1.8, zPos - 1.5);
        pillar.castShadow = true;
        canopyGroup.add(pillar);
      });

      const roofGeo = new THREE.BoxGeometry(17.2, 0.16, 4.4);
      const roofMat = new THREE.MeshStandardMaterial({ color: 0x1e3a5f, metalness: 0.5, roughness: 0.3 });
      const roof = new THREE.Mesh(roofGeo, roofMat);
      roof.position.set(0, 3.65, zPos - 0.5);
      roof.castShadow = true;
      canopyGroup.add(roof);

      // Under-canopy light strip
      const lightStrip = new THREE.Mesh(
        new THREE.BoxGeometry(16.0, 0.05, 0.15),
        new THREE.MeshBasicMaterial({ color: 0x93c5fd })
      );
      lightStrip.position.set(0, 3.54, zPos - 0.5);
      canopyGroup.add(lightStrip);
      this.scene.add(canopyGroup);

      // 4 Bays per station
      bayXPositions.forEach((xPos, bIdx) => {
        const bayId = `S${sIdx + 1}-B${bIdx + 1}`;
        this.createBay(bayId, xPos, zPos, bIdx);
      });
    });
  }

  createBay(bayId, x, z, bayIdx) {
    const group = new THREE.Group();
    group.position.set(x, 0, z);

    // Parking pad
    const padGeo = new THREE.BoxGeometry(3.2, 0.05, 4.2);
    const padMat = new THREE.MeshStandardMaterial({ color: 0x263248, roughness: 0.8 });
    const pad = new THREE.Mesh(padGeo, padMat);
    pad.position.set(0, 0.025, 0);
    pad.receiveShadow = true;
    pad.userData.bayId = bayId;
    group.add(pad);
    this.clickables.push(pad);

    // Glowing status border ring around the bay
    const ringGeo = new THREE.RingGeometry(1.3, 1.45, 32);
    const ringMat = new THREE.MeshBasicMaterial({ color: 0x10b981, side: THREE.DoubleSide });
    const ring = new THREE.Mesh(ringGeo, ringMat);
    ring.rotation.x = -Math.PI / 2;
    ring.position.set(0, 0.06, 0.2);
    group.add(ring);

    // Charger Pedestal (size/color varies by charger type)
    const isUltra = bayIdx === 3;
    const isFast = bayIdx === 1 || bayIdx === 2;
    const pedHeight = isUltra ? 2.1 : isFast ? 1.7 : 1.3;
    const pedColor = isUltra ? 0x0284c7 : isFast ? 0x334155 : 0x475569;

    const ped = new THREE.Mesh(
      new THREE.BoxGeometry(0.55, pedHeight, 0.4),
      new THREE.MeshStandardMaterial({ color: pedColor, metalness: 0.4, roughness: 0.35 })
    );
    ped.position.set(0, pedHeight / 2, -1.65);
    ped.castShadow = true;
    ped.userData.bayId = bayId;
    group.add(ped);
    this.clickables.push(ped);

    // Status LED bar on pedestal
    const ledMat = new THREE.MeshBasicMaterial({ color: 0x10b981 });
    const led = new THREE.Mesh(new THREE.BoxGeometry(0.42, 0.14, 0.42), ledMat);
    led.position.set(0, pedHeight - 0.2, -1.65);
    group.add(led);

    // Subtle charging cable curve (visible when occupied)
    const cableCurve = new THREE.QuadraticBezierCurve3(
      new THREE.Vector3(0.2, pedHeight * 0.65, -1.45),
      new THREE.Vector3(0.5, 0.3, -0.8),
      new THREE.Vector3(0.4, 0.55, -0.2)
    );
    const cable = new THREE.Mesh(
      new THREE.TubeGeometry(cableCurve, 14, 0.03, 8, false),
      new THREE.MeshStandardMaterial({ color: 0x0f172a, roughness: 0.6 })
    );
    cable.visible = false;
    group.add(cable);

    this.scene.add(group);
    this.bayObjects.set(bayId, {
      bayId,
      worldPos: new THREE.Vector3(x, 0, z),
      padMat,
      ledMat,
      ringMat,
      ringMesh: ring,
      cableMesh: cable,
      data: null,
      vehicleEntry: null
    });
  }

  createVehicleMesh(category, bayId, isPriority) {
    const group = new THREE.Group();
    const isTwoWheeler = category === 'Two-Wheeler';
    const isSuv = category === 'SUV EV';

    const bodyColor = isPriority ? 0xef4444 : isSuv ? 0x3b82f6 : isTwoWheeler ? 0x10b981 : 0x06b6d4;
    const bodyMat = new THREE.MeshStandardMaterial({ color: bodyColor, metalness: 0.45, roughness: 0.28 });
    const glassMat = new THREE.MeshStandardMaterial({ color: 0x0f172a, metalness: 0.8, roughness: 0.15 });
    const wheelMat = new THREE.MeshStandardMaterial({ color: 0x111827, roughness: 0.8 });

    if (isTwoWheeler) {
      // Electric Scooter / Bike
      const frame = new THREE.Mesh(new THREE.BoxGeometry(0.45, 0.38, 1.45), bodyMat);
      frame.position.set(0, 0.45, 0);
      frame.castShadow = true;
      frame.userData.bayId = bayId;
      group.add(frame);

      const handle = new THREE.Mesh(new THREE.BoxGeometry(0.65, 0.08, 0.12), glassMat);
      handle.position.set(0, 0.92, -0.45);
      group.add(handle);

      const stem = new THREE.Mesh(new THREE.CylinderGeometry(0.04, 0.04, 0.5, 8), glassMat);
      stem.position.set(0, 0.72, -0.45);
      group.add(stem);

      [-0.5, 0.5].forEach(wz => {
        const wheel = new THREE.Mesh(new THREE.CylinderGeometry(0.24, 0.24, 0.14, 16), wheelMat);
        wheel.rotation.z = Math.PI / 2;
        wheel.position.set(0, 0.24, wz);
        group.add(wheel);
      });
    } else {
      // Sedan or SUV
      const length = isSuv ? 3.05 : 2.85;
      const width = isSuv ? 1.55 : 1.45;
      const bodyHeight = isSuv ? 0.68 : 0.52;
      const cabinHeight = isSuv ? 0.58 : 0.44;

      const chassis = new THREE.Mesh(new THREE.BoxGeometry(width, bodyHeight, length), bodyMat);
      chassis.position.set(0, 0.28 + bodyHeight / 2, 0);
      chassis.castShadow = true;
      chassis.userData.bayId = bayId;
      group.add(chassis);

      const cabin = new THREE.Mesh(
        new THREE.BoxGeometry(width * 0.84, cabinHeight, length * 0.54),
        glassMat
      );
      cabin.position.set(0, 0.28 + bodyHeight + cabinHeight / 2 - 0.02, 0.08);
      cabin.castShadow = true;
      cabin.userData.bayId = bayId;
      group.add(cabin);

      // Headlights
      const headMat = new THREE.MeshBasicMaterial({ color: 0xfef08a });
      [-0.45, 0.45].forEach(hx => {
        const hl = new THREE.Mesh(new THREE.BoxGeometry(0.22, 0.1, 0.06), headMat);
        hl.position.set(hx, 0.52, -length / 2 - 0.01);
        group.add(hl);
      });

      // 4 Wheels
      const wheelOffsets = [
        [-width / 2, -length * 0.32],
        [width / 2, -length * 0.32],
        [-width / 2, length * 0.32],
        [width / 2, length * 0.32]
      ];
      wheelOffsets.forEach(([wx, wz]) => {
        const wheel = new THREE.Mesh(new THREE.CylinderGeometry(0.28, 0.28, 0.2, 16), wheelMat);
        wheel.rotation.z = Math.PI / 2;
        wheel.position.set(wx, 0.28, wz);
        group.add(wheel);
      });
    }

    return group;
  }

  updateFromStatus(statusData) {
    if (!statusData || !statusData.stations) return;

    statusData.stations.forEach(station => {
      station.bays.forEach(bay => {
        const entry = this.bayObjects.get(bay.bayId);
        if (!entry) return;
        entry.data = bay;

        if (bay.occupied && bay.session) {
          const isPrio = bay.session.priority;
          const color = isPrio ? 0xef4444 : 0xf59e0b;
          entry.ledMat.color.setHex(color);
          entry.ringMat.color.setHex(color);
          entry.cableMesh.visible = true;

          // Spawn vehicle if not already in bay or if vehicle changed
          if (!entry.vehicleEntry || entry.vehicleEntry.vehicleId !== bay.session.vehicleId) {
            if (entry.vehicleEntry) {
              this.scene.remove(entry.vehicleEntry.mesh);
            }
            const mesh = this.createVehicleMesh(bay.session.category, bay.bayId, isPrio);
            // Start slightly behind the bay in the driveway and animate driving in
            mesh.position.set(entry.worldPos.x, 0, entry.worldPos.z + 3.4);
            this.scene.add(mesh);
            entry.vehicleEntry = {
              vehicleId: bay.session.vehicleId,
              mesh,
              targetZ: entry.worldPos.z + 0.15,
              leaving: false
            };
          }
        } else {
          entry.ledMat.color.setHex(0x10b981);
          entry.ringMat.color.setHex(0x10b981);
          entry.cableMesh.visible = false;

          if (entry.vehicleEntry && !entry.vehicleEntry.leaving) {
            entry.vehicleEntry.leaving = true;
            entry.vehicleEntry.targetZ = entry.worldPos.z + 4.5;
          }
        }
      });
    });
  }

  setupInteraction() {
    const raycaster = new THREE.Raycaster();
    const pointer = new THREE.Vector2();
    let downPos = { x: 0, y: 0 };

    const dom = this.renderer.domElement;

    dom.addEventListener('pointerdown', e => {
      downPos = { x: e.clientX, y: e.clientY };
    });

    dom.addEventListener('pointermove', e => {
      const rect = dom.getBoundingClientRect();
      pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
      pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
      raycaster.setFromCamera(pointer, this.camera);

      const hits = raycaster.intersectObjects(this.getAllInteractiveMeshes(), false);
      if (hits.length > 0) {
        this.hoveredBayId = hits[0].object.userData.bayId;
        dom.style.cursor = 'pointer';
      } else {
        this.hoveredBayId = null;
        dom.style.cursor = 'grab';
      }
    });

    dom.addEventListener('pointerup', e => {
      const dist = Math.hypot(e.clientX - downPos.x, e.clientY - downPos.y);
      if (dist > 6) return; // Ignore orbit drags

      const rect = dom.getBoundingClientRect();
      pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
      pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
      raycaster.setFromCamera(pointer, this.camera);

      const hits = raycaster.intersectObjects(this.getAllInteractiveMeshes(), false);
      if (hits.length > 0) {
        const bayId = hits[0].object.userData.bayId;
        const entry = this.bayObjects.get(bayId);
        if (entry && entry.data && this.onBayClick) {
          this.onBayClick(entry.data);
        }
      }
    });
  }

  getAllInteractiveMeshes() {
    const list = [...this.clickables];
    this.bayObjects.forEach(entry => {
      if (entry.vehicleEntry && entry.vehicleEntry.mesh) {
        entry.vehicleEntry.mesh.traverse(child => {
          if (child.isMesh && child.userData.bayId) {
            list.push(child);
          }
        });
      }
    });
    return list;
  }

  animate() {
    requestAnimationFrame(() => this.animate());
    const t = performance.now() * 0.004;

    this.bayObjects.forEach(entry => {
      // Hover highlight
      const isHovered = this.hoveredBayId === entry.bayId;
      entry.padMat.emissive.setHex(isHovered ? 0x1d4ed8 : 0x000000);

      // Pulse ring when occupied
      if (entry.data && entry.data.occupied) {
        const s = 1.0 + Math.sin(t * 1.5) * 0.06;
        entry.ringMesh.scale.set(s, s, 1);
      } else {
        entry.ringMesh.scale.set(1, 1, 1);
      }

      // Smooth drive-in / drive-out animation
      if (entry.vehicleEntry) {
        const ve = entry.vehicleEntry;
        const dz = ve.targetZ - ve.mesh.position.z;
        ve.mesh.position.z += dz * 0.1;

        if (ve.leaving && Math.abs(dz) < 0.15) {
          this.scene.remove(ve.mesh);
          entry.vehicleEntry = null;
        }
      }
    });

    this.controls.update();
    this.renderer.render(this.scene, this.camera);
  }
}

