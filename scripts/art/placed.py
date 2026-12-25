"""Real sizes in centimeters along the longest side, and how each thing rests: up, back (front up), side, or three angles."""
from placing import read

PLACED = read("""
coin 3.5, note 15, notes 15, bundle 17, matches 7, mug 11, playing_cards 12 back, batteries 6, toothpaste 17, toilet_paper 11, paperback 18, rubber_duck 10, wallet 11, toy_car 9, cigarettes 9 back, sunglasses 15, alarm_clock 15,
teddy_bear 32, umbrella 95 0 0 53, snow_globe 12, perfume 11, steel_lighter 8, calculator 14, flip_phone 15, earphones 7, memory_stick 6, cassette_player 17 back, speaker 24, memory_module 13 back, smartphone 15 back, hard_drive 14.7,
game_handheld 17 back, photo_camera 14, processor 4.5, laptop 34, graphics_card 28 back, old_coin 3.8 back, silver_spoons 19 back, gold_ring 2.6 back, candlestick 30, wristwatch 22 back, pearl_necklace 18, gold_chain 18, porcelain_vase 34,
music_box 17, silver_bar 22, oil_painting 48 back, gemstone 3, gold_watch 20 back, gold_bar 23, unit_patch 9 back, dog_tags 14 back, id_card 11 back, marked_map 34, code_book 18, service_medal 10 back, film_canister 8, aerial_photos 26,
sealed_orders 28, key_card 11 back, encrypted_drive 15, flight_recorder 48, sealed_case 46, golden_duck 22, tin_robot 24, chess_king 11, ship_in_bottle 30, brass_globe 38, crystal_skull 19, toy_locomotive 28, star_stone 20""")
